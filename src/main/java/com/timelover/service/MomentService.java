package com.timelover.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.timelover.entity.Moment;

import java.util.List;
import java.util.Map;

public interface MomentService extends IService<Moment> {

    /**
     * 按年月查询时光轴记录（支持折叠）
     */
    List<Moment> selectByCoupleId(Long coupleId);

    /**
     * 按年月分组统计
     */
    List<Map<String, Object>> countByMonth(Long coupleId);

    /**
     * 查询指定月份的记录
     */
    List<Moment> selectByMonth(Long coupleId, String month);

    /**
     * 查询最近的N条记录
     */
    List<Moment> selectRecent(Long coupleId, int limit);

    /**
     * 创建时光轴记录
     */
    Moment createMoment(Moment moment);

    /**
     * 更新时光轴记录
     */
    Moment updateMoment(Moment moment);

    /**
     * 删除时光轴记录（软删除）
     */
    boolean softDelete(Long id, Long coupleId);

    /**
     * 搜索时光轴内容
     */
    List<Moment> searchByKeyword(Long coupleId, String keyword);

    /**
     * 获取按年月分组的时光轴列表（树形结构）
     */
    Map<String, Object> getTimelineGrouped(Long coupleId);

    /**
     * 获取时光轴详情
     */
    Moment getMomentDetail(Long id, Long coupleId);

    /**
     * 批量删除时光轴记录
     */
    boolean batchSoftDelete(List<Long> ids, Long coupleId);
}