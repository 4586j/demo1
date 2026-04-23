package com.timelover.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.timelover.dto.LoginDTO;
import com.timelover.entity.Couple;
import com.timelover.entity.User;
import com.timelover.mapper.CoupleMapper;
import com.timelover.mapper.UserMapper;
import com.timelover.utils.JwtUtils;
import com.timelover.utils.WechatUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final CoupleMapper coupleMapper;
    private final AnniversaryService anniversaryService;
    private final WechatUtils wechatUtils;
    private final JwtUtils jwtUtils;
    private final RedisTemplate<String, String> redisTemplate;

    private static final String INVITE_CODE_PREFIX = "invite:";
    private static final long INVITE_CODE_EXPIRE = 86400; // 24小时

    // ==================== 原有的方法 ====================

    /**
     * 用户登录或注册
     */
    @Transactional
    public User loginOrRegister(String openid, String nickname, String avatarUrl, Integer gender) {
        // 1. 查询用户是否存在
        User user = userMapper.selectByOpenid(openid);

        if (user != null) {
            // 用户已存在，直接返回（不更新资料）
            log.info("用户已存在: openid={}", openid);
            return user;
        } else {
            // 新用户注册
            log.info("新用户注册: openid={}", openid);
            user = new User();
            user.setOpenid(openid);
            user.setNickname(nickname);
            user.setAvatarUrl(avatarUrl);
            user.setGender(gender);
            userMapper.insert(user);
            return user;
        }
    }

    /**
     * 微信登录完整流程
     */
    @Transactional
    public Map<String, Object> wechatLogin(LoginDTO loginDTO) {
        Map<String, Object> result = new HashMap<>();

        // 1. 调用微信接口获取openid
        JSONObject wxResult = wechatUtils.code2Session(loginDTO.getCode());

        if (wxResult.containsKey("errcode")) {
            log.error("微信登录失败: {}", wxResult);
            throw new RuntimeException("微信登录失败: " + wxResult.getStr("errmsg"));
        }

        String openid = wxResult.getStr("openid");
        String sessionKey = wxResult.getStr("session_key");
        String unionid = wxResult.getStr("unionid");

        log.info("微信登录成功: openid={}, unionid={}", openid, unionid);

        // 2. 保存或更新用户信息
        User user = loginOrRegister(openid, loginDTO.getNickname(),
                loginDTO.getAvatarUrl(), loginDTO.getGender());

        // 3. 将session_key存入Redis
        redisTemplate.opsForValue().set(
                "session_key:" + openid,
                sessionKey,
                7200,
                TimeUnit.SECONDS
        );

        // 4. 生成JWT Token
        String token = jwtUtils.generateToken(openid);
        String refreshToken = jwtUtils.refreshToken(openid);

        // 5. 检查是否已绑定情侣
        boolean isBound = user.getCoupleId() != null;
        Long coupleId = user.getCoupleId();

        // 6. 构建返回结果
        result.put("token", token);
        result.put("refreshToken", refreshToken);
        result.put("userInfo", buildUserInfo(user, isBound, coupleId));
        result.put("isNewUser", user.getCreatedAt().isAfter(LocalDateTime.now().minusSeconds(5)));
        result.put("isBound", isBound);

        if (isBound) {
            result.put("coupleId", coupleId);
            // 获取伴侣信息
            User partner = userMapper.selectPartner(coupleId, openid);
            if (partner != null) {
                result.put("partner", buildSimpleUserInfo(partner));
            }
        }

        // 7. 处理邀请码绑定
        if (StrUtil.isNotBlank(loginDTO.getInviteCode())) {
            try {
                Couple couple = bindByInviteCode(openid, loginDTO.getInviteCode());
                result.put("bindSuccess", true);
                result.put("isBound", true);
                result.put("coupleId", couple.getId());
            } catch (Exception e) {
                log.error("邀请码绑定失败: {}", e.getMessage());
                result.put("bindError", e.getMessage());
            }
        }

        return result;
    }

    /**
     * 特殊登录：仅根据 openid 和用户名生成 token，不调用微信接口
     * 用于SSL证书问题导致无法获取code时的临时解决方案
     */
    public Map<String, Object> specialLogin(String openid, String username) {
        // 1. 查询用户是否存在
        User user = userMapper.selectByOpenid(openid);
        if (user == null) {
            throw new RuntimeException("openid未注册，请先正常登录一次或手动在数据库添加用户记录");
        }

        // 2. 校验用户名是否匹配（防止用别人的openid登录）
        if (username != null && !username.equals(user.getNickname())) {
            throw new RuntimeException("用户名与openid不匹配");
        }

        // 3. 生成JWT token
        String token = jwtUtils.generateToken(openid);
        String refreshToken = jwtUtils.refreshToken(openid);

        // 4. 检查是否已绑定情侣
        boolean isBound = user.getCoupleId() != null;
        Long coupleId = user.getCoupleId();

        // 5. 构建返回结果（与正常登录格式保持一致）
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("refreshToken", refreshToken);
        result.put("userInfo", buildUserInfo(user, isBound, coupleId));
        result.put("isNewUser", false);  // 特殊登录不认为是新用户
        result.put("isBound", isBound);

        if (isBound) {
            result.put("coupleId", coupleId);
            User partner = userMapper.selectPartner(coupleId, openid);
            if (partner != null) {
                result.put("partner", buildSimpleUserInfo(partner));
            }
        }

        log.info("特殊登录成功: openid={}, username={}", openid, username);
        return result;
    }

    public String generateInviteCode(String openid) {
        // 1. 检查用户
        User user = userMapper.selectByOpenid(openid);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        // 2. 检查是否已有情侣
        if (user.getCoupleId() != null) {
            throw new RuntimeException("您已经绑定过情侣关系了");
        }

        // 3. 检查是否已有未过期的邀请码 (防重复生成)
        String existingCodeKey = "user_invite:" + openid;
        String existingCode = redisTemplate.opsForValue().get(existingCodeKey);
        if (existingCode != null && Boolean.TRUE.equals(redisTemplate.hasKey(INVITE_CODE_PREFIX + existingCode))) {
            return existingCode; // 返回已有的邀请码
        }

        // 4. 生成新邀请码
        String newInviteCode = generateRandomInviteCode();

        // 5. 存入Redis: 1) 邀请码->用户 2) 用户->邀请码 (用于防重复)
        redisTemplate.opsForValue().set(
                INVITE_CODE_PREFIX + newInviteCode,
                openid,
                INVITE_CODE_EXPIRE,
                TimeUnit.SECONDS
        );
        redisTemplate.opsForValue().set(
                existingCodeKey,
                newInviteCode,
                INVITE_CODE_EXPIRE,
                TimeUnit.SECONDS
        );

        log.info("邀请码生成成功: openid={}, code={}", openid, newInviteCode);
        return newInviteCode;
    }

    private String generateRandomInviteCode() {
        String characters = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
        SecureRandom random = new SecureRandom();
        StringBuilder codeBuilder = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            int index = random.nextInt(characters.length());
            codeBuilder.append(characters.charAt(index));
        }
        return codeBuilder.toString();
    }

    /**
     * 通过邀请码绑定 (修正版)
     */
    @Transactional
    public Couple bindByInviteCode(String inviteeOpenid, String inviteCode) {
        // 1. 获取邀请码对应的发起者
        String inviterOpenid = redisTemplate.opsForValue().get(INVITE_CODE_PREFIX + inviteCode);
        if (inviterOpenid == null) {
            throw new RuntimeException("邀请码无效或已过期");
        }

        // 2. 检查双方用户是否存在且未绑定
        User inviter = userMapper.selectByOpenid(inviterOpenid);
        User invitee = userMapper.selectByOpenid(inviteeOpenid);
        if (inviter == null || invitee == null) {
            throw new RuntimeException("用户不存在");
        }
        if (inviter.getCoupleId() != null || invitee.getCoupleId() != null) {
            throw new RuntimeException("您或对方已经绑定过情侣关系了");
        }
        if (inviterOpenid.equals(inviteeOpenid)) {
            throw new RuntimeException("不能绑定自己");
        }

        // 3. 创建情侣记录
        Couple couple = new Couple();
        couple.setStatus(CoupleStatus.ACTIVE);
        couple.setCoupleCode(inviteCode);
        couple.setCreatedAt(LocalDateTime.now());
        coupleMapper.insert(couple);

        // 4. 绑定双方用户
        userMapper.bindCouple(inviterOpenid, couple.getId());
        userMapper.bindCouple(inviteeOpenid, couple.getId());

        // 5. 清理Redis中的邀请码
        redisTemplate.delete(INVITE_CODE_PREFIX + inviteCode);
        redisTemplate.delete("user_invite:" + inviterOpenid);

        // 6. 创建纪念日
        anniversaryService.initDefaultAnniversaries(couple.getId(), LocalDate.now());

        log.info("情侣绑定成功: inviter={}, invitee={}, coupleId={}",
                inviterOpenid, inviteeOpenid, couple.getId());
        return couple;
    }

    /**
     * 解绑情侣关系
     */
    @Transactional
    public void unbindCouple(String openid) {
        User user = userMapper.selectByOpenid(openid);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (user.getCoupleId() == null) {
            throw new RuntimeException("您还未绑定情侣关系");
        }

        Long coupleId = user.getCoupleId();
        Couple couple = coupleMapper.selectById(coupleId);
        if (couple == null) {
            throw new RuntimeException("情侣关系不存在");
        }

        // 1. 解绑当前用户
        userMapper.unbindCouple(openid);

        // 2. 查询关系中的另一方
        List<User> partner = coupleMapper.selectCoupleUsers(coupleId).stream()
                .filter(u -> !u.getOpenid().equals(openid))
                .collect(Collectors.toList());

        // 3. 如果存在另一方，也解绑对方
        if (!partner.isEmpty()) {
            userMapper.unbindCouple(partner.get(0).getOpenid());
        }

        // 4. 逻辑删除该情侣记录
        coupleMapper.logicalDelete(coupleId);

        log.info("情侣关系已解除: openid={}, coupleId={} (逻辑删除)", openid, coupleId);
    }

    /**
     * 获取情侣信息
     */
    public Map<String, Object> getCoupleInfo(String openid) {
        User currentUser = userMapper.selectByOpenid(openid);
        if (currentUser == null) {
            throw new RuntimeException("用户不存在");
        }

        if (currentUser.getCoupleId() == null) {
            return null;
        }

        Couple couple = coupleMapper.selectById(currentUser.getCoupleId());
        if (couple == null || couple.getDeleted() == 1) {
            return null;
        }

        Map<String, Object> info = new HashMap<>();
        info.put("coupleId", couple.getId());
        info.put("coupleCode", couple.getCoupleCode());
        info.put("status", couple.getStatus());
        info.put("createdAt", couple.getCreatedAt());

        List<User> coupleUsers = coupleMapper.selectCoupleUsers(couple.getId());

        User me = coupleUsers.stream()
                .filter(u -> u.getOpenid().equals(openid))
                .findFirst()
                .orElse(null);

        User partner = coupleUsers.stream()
                .filter(u -> !u.getOpenid().equals(openid))
                .findFirst()
                .orElse(null);

        info.put("me", buildSimpleUserInfo(me));
        info.put("partner", buildSimpleUserInfo(partner));
        info.put("isComplete", coupleUsers.size() == 2);

        if (couple.getCreatedAt() != null) {
            long days = ChronoUnit.DAYS.between(couple.getCreatedAt().toLocalDate(), LocalDate.now());
            info.put("togetherDays", days);
        }

        return info;
    }

    /**
     * 获取用户信息
     */
    public User getUserInfo(String openid) {
        return userMapper.selectByOpenid(openid);
    }

    /**
     * 更新用户信息
     */
    @Transactional
    public void updateUserInfo(String openid, String nickname, String avatarUrl, Integer gender) {
        int result = userMapper.updateUserInfo(openid, nickname, avatarUrl, gender);
        if (result > 0) {
            log.info("更新用户信息成功: openid={}", openid);
        } else {
            throw new RuntimeException("更新用户信息失败");
        }
    }

    /**
     * 获取session_key
     */
    public String getSessionKey(String openid) {
        return redisTemplate.opsForValue().get("session_key:" + openid);
    }

    /**
     * 退出登录
     */
    public void logout(String openid) {
        redisTemplate.delete("session_key:" + openid);
        log.info("用户退出登录: openid={}", openid);
    }

    /**
     * 刷新Token
     */
    public Map<String, String> refreshToken(String refreshToken) {
        if (jwtUtils.validateToken(refreshToken)) {
            String openid = jwtUtils.getOpenidFromToken(refreshToken);
            String newToken = jwtUtils.generateToken(openid);
            String newRefreshToken = jwtUtils.refreshToken(openid);

            Map<String, String> tokens = new HashMap<>();
            tokens.put("token", newToken);
            tokens.put("refreshToken", newRefreshToken);

            return tokens;
        } else {
            throw new RuntimeException("Refresh Token无效或已过期");
        }
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 构建用户信息返回对象
     */
    private Map<String, Object> buildUserInfo(User user, boolean isBound, Long coupleId) {
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("openid", user.getOpenid());
        userInfo.put("nickname", user.getNickname());
        userInfo.put("avatarUrl", user.getAvatarUrl());
        userInfo.put("gender", user.getGender());
        userInfo.put("isBound", isBound);
        userInfo.put("coupleId", coupleId);
        userInfo.put("createdAt", user.getCreatedAt());
        return userInfo;
    }

    /**
     * 构建简单用户信息
     */
    private Map<String, Object> buildSimpleUserInfo(User user) {
        if (user == null) {
            return null;
        }

        Map<String, Object> info = new HashMap<>();
        info.put("id", user.getId());
        info.put("openid", user.getOpenid());
        info.put("nickname", user.getNickname());
        info.put("avatarUrl", user.getAvatarUrl());
        info.put("gender", user.getGender());
        return info;
    }
}