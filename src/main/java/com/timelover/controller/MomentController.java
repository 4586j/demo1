package com.timelover.controller;

import com.timelover.entity.Moment;
import com.timelover.service.MomentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/moment")
@RequiredArgsConstructor
public class MomentController {

    private final MomentService momentService;

    /**
     * 创建时光轴记录
     */
    @PostMapping("/create")
    public Result<Moment> createMoment(@Valid @RequestBody Moment moment) {
        try {
            Moment created = momentService.createMoment(moment);
            return Result.success("创建成功", created);
        } catch (Exception e) {
            log.error("创建时光轴记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新时光轴记录
     */
    @PutMapping("/update")
    public Result<Moment> updateMoment(@Valid @RequestBody Moment moment) {
        try {
            Moment updated = momentService.updateMoment(moment);
            return Result.success("更新成功", updated);
        } catch (Exception e) {
            log.error("更新时光轴记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除时光轴记录
     */
    @DeleteMapping("/delete/{id}")
    public Result<Boolean> deleteMoment(
            @PathVariable Long id,
            @RequestParam Long coupleId) {
        try {
            boolean success = momentService.softDelete(id, coupleId);
            if (success) {
                return Result.success("删除成功", true);
            }
            return Result.error("删除失败，记录不存在或无权限");
        } catch (Exception e) {
            log.error("删除时光轴记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量删除时光轴记录
     */
    @DeleteMapping("/batch-delete")
    public Result<Boolean> batchDeleteMoment(
            @RequestBody List<Long> ids,
            @RequestParam Long coupleId) {
        try {
            boolean success = momentService.batchSoftDelete(ids, coupleId);
            if (success) {
                return Result.success("批量删除成功", true);
            }
            return Result.error("部分删除失败");
        } catch (Exception e) {
            log.error("批量删除时光轴记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取时光轴列表（按年月分组）
     */
    @GetMapping("/timeline/{coupleId}")
    public Result<Map<String, Object>> getTimeline(@PathVariable Long coupleId) {
        try {
            Map<String, Object> timeline = momentService.getTimelineGrouped(coupleId);
            return Result.success(timeline);
        } catch (Exception e) {
            log.error("获取时光轴列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取时光轴详情
     */
    @GetMapping("/detail/{id}")
    public Result<Moment> getMomentDetail(
            @PathVariable Long id,
            @RequestParam Long coupleId) {
        try {
            Moment moment = momentService.getMomentDetail(id, coupleId);
            return Result.success(moment);
        } catch (Exception e) {
            log.error("获取时光轴详情失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 按月份查询时光轴记录
     */
    @GetMapping("/month/{coupleId}")
    public Result<List<Moment>> getMomentsByMonth(
            @PathVariable Long coupleId,
            @RequestParam String month) {
        try {
            List<Moment> moments = momentService.selectByMonth(coupleId, month);
            return Result.success(moments);
        } catch (Exception e) {
            log.error("按月份查询时光轴记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取最近的时光轴记录
     */
    @GetMapping("/recent/{coupleId}")
    public Result<List<Moment>> getRecentMoments(
            @PathVariable Long coupleId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            List<Moment> moments = momentService.selectRecent(coupleId, limit);
            return Result.success(moments);
        } catch (Exception e) {
            log.error("获取最近的时光轴记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 搜索时光轴记录
     */
    @GetMapping("/search/{coupleId}")
    public Result<List<Moment>> searchMoments(
            @PathVariable Long coupleId,
            @RequestParam String keyword) {
        try {
            List<Moment> moments = momentService.searchByKeyword(coupleId, keyword);
            return Result.success(moments);
        } catch (Exception e) {
            log.error("搜索时光轴记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取时光轴统计信息
     */
    @GetMapping("/statistics/{coupleId}")
    public Result<Map<String, Object>> getStatistics(@PathVariable Long coupleId) {
        try {
            List<Map<String, Object>> monthCounts = momentService.countByMonth(coupleId);
            List<Moment> allMoments = momentService.selectByCoupleId(coupleId);

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("totalCount", allMoments.size());
            statistics.put("monthCounts", monthCounts);
            statistics.put("firstMoment", allMoments.isEmpty() ? null : allMoments.get(allMoments.size() - 1));
            statistics.put("latestMoment", allMoments.isEmpty() ? null : allMoments.get(0));

            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取时光轴统计信息失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取时光轴列表（不分页）
     */
    @GetMapping("/list/{coupleId}")
    public Result<List<Moment>> getMomentList(@PathVariable Long coupleId) {
        try {
            List<Moment> moments = momentService.selectByCoupleId(coupleId);
            return Result.success(moments);
        } catch (Exception e) {
            log.error("获取时光轴列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 统一返回结果类
     */
    @lombok.Data
    public static class Result<T> {
        private Integer code;
        private String message;
        private T data;

        private Result(Integer code, String message, T data) {
            this.code = code;
            this.message = message;
            this.data = data;
        }

        public static <T> Result<T> success(T data) {
            return new Result<>(200, "success", data);
        }

        public static <T> Result<T> success(String message, T data) {
            return new Result<>(200, message, data);
        }

        public static <T> Result<T> error(String message) {
            return new Result<>(500, message, null);
        }

        public static <T> Result<T> error(Integer code, String message) {
            return new Result<>(code, message, null);
        }
    }
}