package com.timelover.service;

import com.timelover.entity.Spot;
import java.util.List;

public interface SpotService {

    /**
     * 新增地点打卡记录
     * @param spot 地点信息（需包含 coupleId）
     * @return 保存后的实体
     */
    Spot addSpot(Spot spot);

    /**
     * 根据 ID 删除地点（软删除）
     * @param spotId 地点ID
     * @param coupleId 情侣ID，用于权限校验
     * @return 是否成功
     */
    boolean deleteSpot(Long spotId, Long coupleId);

    /**
     * 更新地点信息
     * @param spot 包含更新字段的实体
     * @param coupleId 情侣ID，用于权限校验
     * @return 更新后的实体
     */
    Spot updateSpot(Spot spot, Long coupleId);

    /**
     * 根据 ID 查询单个地点
     * @param spotId 地点ID
     * @param coupleId 情侣ID，用于权限校验
     * @return 地点实体
     */
    Spot getSpotById(Long spotId, Long coupleId);

    /**
     * 查询当前情侣的所有地点列表
     * @param coupleId 情侣ID
     * @return 地点列表
     */
    List<Spot> listSpotsByCoupleId(Long coupleId);
}