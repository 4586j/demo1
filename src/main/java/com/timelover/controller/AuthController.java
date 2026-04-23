package com.timelover.controller;

import com.timelover.common.Result;
import com.timelover.dto.LoginDTO;
import com.timelover.dto.SpecialLoginDTO;
import com.timelover.entity.User;
import com.timelover.service.AuthService;
import com.timelover.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtUtils jwtUtils;

    // 从配置文件读取特殊登录密钥，默认值 ourSecret123
    @Value("${special.login.secret:ourSecret123}")
    private String specialLoginSecret;

    /**
     * 微信登录
     */
    @PostMapping("/login/wechat")
    public Result<Map<String, Object>> wechatLogin(@RequestBody LoginDTO loginDTO) {
        Map<String, Object> result = authService.wechatLogin(loginDTO);
        return Result.success(result);
    }

    /**
     * 特殊登录（绕过微信授权，仅用于临时解决SSL问题）
     * 注意：此接口应仅在开发/紧急情况下使用，上线后需关闭或注释
     */
    @PostMapping("/special-login")
    public Result<Map<String, Object>> specialLogin(@RequestBody SpecialLoginDTO dto,
                                                    HttpServletRequest request) {
        // 1. 简单共享密钥校验
        if (dto.getSecretKey() == null || !dto.getSecretKey().equals(specialLoginSecret)) {
            log.warn("特殊登录密钥错误，请求IP: {}", request.getRemoteAddr());
            return Result.forbidden("无效的特殊登录密钥");
        }

        // 2. 可选：IP白名单校验（如需开启，请取消注释并配置允许的IP）
        // String clientIp = request.getHeader("X-Forwarded-For");
        // if (clientIp == null || clientIp.isEmpty()) clientIp = request.getRemoteAddr();
        // if (!"127.0.0.1".equals(clientIp) && !"你的办公IP".equals(clientIp)) {
        //     log.warn("特殊登录被拒绝，IP不在白名单: {}", clientIp);
        //     return Result.forbidden("IP不允许使用特殊登录");
        // }

        // 3. 调用service
        Map<String, Object> result = authService.specialLogin(dto.getOpenid(), dto.getUsername());
        return Result.success(result);
    }

    /**
     * 生成邀请码
     */
    @PostMapping("/invite/generate")
    public Result<String> generateInviteCode(@RequestHeader("Authorization") String token) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        String inviteCode = authService.generateInviteCode(openid);
        return Result.success("邀请码生成成功", inviteCode);
    }

    /**
     * 通过邀请码绑定情侣
     */
    @PostMapping("/invite/bind")
    public Result<String> bindByInviteCode(
            @RequestHeader("Authorization") String token,
            @RequestBody InviteBindRequest request) {

        // 手动校验
        if (request.getInviteCode() == null || request.getInviteCode().trim().isEmpty()) {
            return Result.badRequest("邀请码不能为空");
        }

        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        authService.bindByInviteCode(openid, request.getInviteCode());
        return Result.success("绑定成功");
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/user/info")
    public Result<User> getUserInfo(@RequestHeader("Authorization") String token) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        User user = authService.getUserInfo(openid);
        return Result.success(user);
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/user/update")
    public Result<Void> updateUserInfo(
            @RequestHeader("Authorization") String token,
            @RequestBody UpdateUserRequest request) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        authService.updateUserInfo(openid, request.getNickname(),
                request.getAvatarUrl(), request.getGender());
        return Result.success();
    }

    /**
     * 获取情侣信息
     */
    @GetMapping("/couple/info")
    public Result<Map<String, Object>> getCoupleInfo(@RequestHeader("Authorization") String token) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        Map<String, Object> coupleInfo = authService.getCoupleInfo(openid);
        return Result.success(coupleInfo);
    }

    /**
     * 解绑情侣关系
     */
    @PostMapping("/couple/unbind")
    public Result<String> unbindCouple(@RequestHeader("Authorization") String token) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        authService.unbindCouple(openid);
        return Result.success("解绑成功");
    }

    /**
     * 刷新Token
     */
    @PostMapping("/token/refresh")
    public Result<Map<String, String>> refreshToken(@RequestBody RefreshTokenRequest request) {

        // 手动校验
        if (request.getRefreshToken() == null || request.getRefreshToken().trim().isEmpty()) {
            return Result.badRequest("Refresh Token不能为空");
        }

        Map<String, String> tokens = authService.refreshToken(request.getRefreshToken());
        return Result.success(tokens);
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader("Authorization") String token) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        authService.logout(openid);
        return Result.success();
    }

    // ==================== 请求DTO ====================

    @lombok.Data
    public static class InviteBindRequest {
        private String inviteCode;
    }

    @lombok.Data
    public static class UpdateUserRequest {
        private String nickname;
        private String avatarUrl;
        private Integer gender;
    }

    @lombok.Data
    public static class RefreshTokenRequest {
        private String refreshToken;
    }
}