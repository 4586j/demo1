package com.timelover.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.timelover.entity.Spot;
import com.timelover.mapper.SpotMapper;
import com.timelover.service.SpotService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SpotServiceImpl implements SpotService {

    private final SpotMapper spotMapper;

    @Override
    @Transactional
    public Spot addSpot(Spot spot) {
        // 基本校验
        Assert.notNull(spot.getCoupleId(), "情侣ID不能为空");
        Assert.hasText(spot.getName(), "地点名称不能为空");
        Assert.notNull(spot.getLatitude(), "纬度不能为空");
        Assert.notNull(spot.getLongitude(), "经度不能为空");

        // 若未填写到访日期，默认为当前日期
        if (spot.getVisitedAt() == null) {
            spot.setVisitedAt(java.time.LocalDate.now());
        }

        spotMapper.insert(spot);
        return spot;
    }

    @Override
    @Transactional
    public boolean deleteSpot(Long spotId, Long coupleId) {
        // 校验该地点是否属于当前情侣，防止越权删除
        Spot exist = getSpotWithPermissionCheck(spotId, coupleId);

        LambdaUpdateWrapper<Spot> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Spot::getId, spotId)
                .eq(Spot::getCoupleId, coupleId)
                .set(Spot::getDeleted, 1)
                .set(Spot::getUpdatedAt, LocalDateTime.now());

        return spotMapper.update(null, wrapper) > 0;
    }

    @Override
    @Transactional
    public Spot updateSpot(Spot spot, Long coupleId) {
        Assert.notNull(spot.getId(), "地点ID不能为空");

        // 权限校验
        Spot exist = getSpotWithPermissionCheck(spot.getId(), coupleId);

        // 只更新允许修改的字段（防止篡改 coupleId、createdAt 等）
        LambdaUpdateWrapper<Spot> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Spot::getId, spot.getId())
                .eq(Spot::getCoupleId, coupleId)
                .set(spot.getName() != null, Spot::getName, spot.getName())
                .set(spot.getAddress() != null, Spot::getAddress, spot.getAddress())
                .set(spot.getLatitude() != null, Spot::getLatitude, spot.getLatitude())
                .set(spot.getLongitude() != null, Spot::getLongitude, spot.getLongitude())
                .set(spot.getIcon() != null, Spot::getIcon, spot.getIcon())
                .set(spot.getNote() != null, Spot::getNote, spot.getNote())
                .set(spot.getVisitedAt() != null, Spot::getVisitedAt, spot.getVisitedAt())
                .set(Spot::getUpdatedAt, LocalDateTime.now());

        spotMapper.update(null, wrapper);
        return getSpotById(spot.getId(), coupleId);
    }

    @Override
    public Spot getSpotById(Long spotId, Long coupleId) {
        return getSpotWithPermissionCheck(spotId, coupleId);
    }

    @Override
    public List<Spot> listSpotsByCoupleId(Long coupleId) {
        LambdaQueryWrapper<Spot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Spot::getCoupleId, coupleId)
                .orderByDesc(Spot::getVisitedAt)
                .orderByDesc(Spot::getCreatedAt);
        return spotMapper.selectList(wrapper);
    }

    /**
     * 私有方法：根据 ID 和 coupleId 查询地点，若不存在或无权限则抛出异常
     */
    private Spot getSpotWithPermissionCheck(Long spotId, Long coupleId) {
        LambdaQueryWrapper<Spot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Spot::getId, spotId)
                .eq(Spot::getCoupleId, coupleId);
        Spot spot = spotMapper.selectOne(wrapper);
        Assert.notNull(spot, "地点不存在或无权访问");
        return spot;
    }
}