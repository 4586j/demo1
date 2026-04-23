package com.timelover.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.timelover.entity.Moment;
import com.timelover.entity.User;
import com.timelover.mapper.MomentMapper;
import com.timelover.mapper.UserMapper;
import com.timelover.service.MomentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MomentServiceImpl extends ServiceImpl<MomentMapper, Moment> implements MomentService {

    private final MomentMapper momentMapper;
    private final UserMapper userMapper;

    @Override
    public List<Moment> selectByCoupleId(Long coupleId) {
        return momentMapper.selectByCoupleId(coupleId);
    }

    @Override
    public List<Map<String, Object>> countByMonth(Long coupleId) {
        return momentMapper.countByMonth(coupleId);
    }

    @Override
    public List<Moment> selectByMonth(Long coupleId, String month) {
        return momentMapper.selectByMonth(coupleId, month);
    }

    @Override
    public List<Moment> selectRecent(Long coupleId, int limit) {
        return momentMapper.selectRecent(coupleId, limit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Moment createMoment(Moment moment) {
        // 参数校验
        validateMoment(moment);

        // 设置创建时间
        moment.setCreatedAt(LocalDateTime.now());

        // 插入数据库
        int rows = momentMapper.insertMoment(moment);
        if (rows > 0) {
            log.info("创建时光轴记录成功，id: {}, coupleId: {}", moment.getId(), moment.getCoupleId());
            return moment;
        }
        throw new RuntimeException("创建时光轴记录失败");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Moment updateMoment(Moment moment) {
        // 参数校验
        if (moment.getId() == null) {
            throw new IllegalArgumentException("时光轴ID不能为空");
        }
        validateMoment(moment);

        // 检查记录是否存在且属于该作者
        Moment existingMoment = getById(moment.getId());
        if (existingMoment == null) {
            throw new RuntimeException("时光轴记录不存在");
        }
        if (!existingMoment.getAuthorOpenid().equals(moment.getAuthorOpenid())) {
            throw new RuntimeException("无权修改他人的时光轴记录");
        }

        // 设置更新时间
        moment.setUpdatedAt(LocalDateTime.now());

        // 更新数据库
        int rows = momentMapper.updateMoment(moment);
        if (rows > 0) {
            log.info("更新时光轴记录成功，id: {}", moment.getId());
            return moment;
        }
        throw new RuntimeException("更新时光轴记录失败");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean softDelete(Long id, Long coupleId) {
        if (id == null || coupleId == null) {
            throw new IllegalArgumentException("参数不能为空");
        }

        int rows = momentMapper.softDelete(id, coupleId);
        if (rows > 0) {
            log.info("软删除时光轴记录成功，id: {}, coupleId: {}", id, coupleId);
            return true;
        }
        return false;
    }

    @Override
    public List<Moment> searchByKeyword(Long coupleId, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return new ArrayList<>();
        }
        return momentMapper.searchByKeyword(coupleId, keyword);
    }

    @Override
    public Map<String, Object> getTimelineGrouped(Long coupleId) {
        // 获取所有时光轴记录
        List<Moment> moments = selectByCoupleId(coupleId);

        // 按年月分组
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy年MM月");
        Map<String, List<Moment>> groupedMoments = moments.stream()
                .collect(Collectors.groupingBy(
                        moment -> moment.getCreatedAt().format(formatter),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("total", moments.size());
        result.put("groups", groupedMoments);
        result.put("monthCounts", countByMonth(coupleId));

        return result;
    }

    @Override
    public Moment getMomentDetail(Long id, Long coupleId) {
        LambdaQueryWrapper<Moment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Moment::getId, id)
                .eq(Moment::getCoupleId, coupleId);

        Moment moment = getOne(wrapper);
        if (moment == null) {
            throw new RuntimeException("时光轴记录不存在");
        }

        // 可以在这里补充作者信息
        enrichMomentWithAuthorInfo(Collections.singletonList(moment));

        return moment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchSoftDelete(List<Long> ids, Long coupleId) {
        if (ids == null || ids.isEmpty() || coupleId == null) {
            return false;
        }

        int successCount = 0;
        for (Long id : ids) {
            try {
                int rows = momentMapper.softDelete(id, coupleId);
                if (rows > 0) {
                    successCount++;
                }
            } catch (Exception e) {
                log.error("批量删除时光轴记录失败，id: {}", id, e);
            }
        }

        log.info("批量软删除时光轴记录完成，成功: {}/{}", successCount, ids.size());
        return successCount == ids.size();
    }

    /**
     * 校验时光轴参数
     */
    private void validateMoment(Moment moment) {
        if (moment.getCoupleId() == null) {
            throw new IllegalArgumentException("情侣ID不能为空");
        }
        if (!StringUtils.hasText(moment.getAuthorOpenid())) {
            throw new IllegalArgumentException("作者openid不能为空");
        }
        if (!StringUtils.hasText(moment.getContent())) {
            throw new IllegalArgumentException("内容不能为空");
        }
        if (moment.getContent().length() > 500) {
            throw new IllegalArgumentException("内容长度不能超过500字");
        }
    }

    /**
     * 补充作者信息
     */
    private void enrichMomentWithAuthorInfo(List<Moment> moments) {
        if (moments == null || moments.isEmpty()) {
            return;
        }

        // 收集所有作者的openid
        Set<String> openids = moments.stream()
                .map(Moment::getAuthorOpenid)
                .collect(Collectors.toSet());

        // 批量查询用户信息
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(User::getOpenid, openids);
        List<User> users = userMapper.selectList(wrapper);

        // 构建openid到用户的映射
        Map<String, User> userMap = users.stream()
                .collect(Collectors.toMap(User::getOpenid, user -> user));

        // 可以将用户信息附加到Moment对象的扩展字段中（如果Moment有transient字段的话）
        // 这里暂时不做处理，可以根据需要扩展
    }
}