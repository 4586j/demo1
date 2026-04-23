package com.timelover.controller;

import com.timelover.common.Result;
import com.timelover.entity.Anniversary;
import com.timelover.service.AnniversaryService;
import com.timelover.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/anniversary")
@RequiredArgsConstructor
public class AnniversaryController {

    private final AnniversaryService anniversaryService;
    private final JwtUtils jwtUtils;

    /**
     * 获取纪念日倒计时列表
     */
    @GetMapping("/countdown")
    public Result<List<Map<String, Object>>> getCountdownList(
            @RequestHeader("Authorization") String token) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        List<Map<String, Object>> list = anniversaryService.getCountdownList(openid);
        return Result.success(list);
    }

    /**
     * 获取即将到来的纪念日
     */
    @GetMapping("/upcoming")
    public Result<List<Map<String, Object>>> getUpcomingAnniversaries(
            @RequestHeader("Authorization") String token,
            @RequestParam(defaultValue = "7") int days) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        List<Map<String, Object>> list = anniversaryService.getUpcomingAnniversaries(openid, days);
        return Result.success(list);
    }

    /**
     * 获取指定月份的纪念日
     */
    @GetMapping("/month/{month}")
    public Result<List<Anniversary>> getAnniversariesByMonth(
            @RequestHeader("Authorization") String token,
            @PathVariable int month) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        List<Anniversary> list = anniversaryService.getAnniversariesByMonth(openid, month);
        return Result.success(list);
    }

    /**
     * 获取纪念日详情
     */
    @GetMapping("/detail/{id}")
    public Result<Map<String, Object>> getAnniversaryDetail(
            @RequestHeader("Authorization") String token,
            @PathVariable Long id) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        Map<String, Object> detail = anniversaryService.getAnniversaryDetail(openid, id);
        return Result.success(detail);
    }

    /**
     * 获取纪念日统计信息
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics(
            @RequestHeader("Authorization") String token) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        Map<String, Object> stats = anniversaryService.getStatistics(openid);
        return Result.success(stats);
    }

    /**
     * 创建纪念日
     */
    @PostMapping("/add")
    public Result<Anniversary> createAnniversary(
            @RequestHeader("Authorization") String token,
            @RequestBody AnniversaryCreateRequest request) {

        // 手动校验
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            return Result.badRequest("标题不能为空");
        }
        if (request.getDate() == null) {
            return Result.badRequest("日期不能为空");
        }

        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));

        Anniversary anniversary = new Anniversary();
        anniversary.setTitle(request.getTitle());
        anniversary.setDate(request.getDate());
        anniversary.setType(request.getType() != null ? request.getType() : "solar");
        anniversary.setIsRepeat(request.getIsRepeat() != null ? request.getIsRepeat() : 1);
        anniversary.setRemindBefore(request.getRemindBefore() != null ? request.getRemindBefore() : 1);
        anniversary.setIcon(request.getIcon() != null ? request.getIcon() : "📅");
        anniversary.setDesc(request.getDesc());

        Anniversary saved = anniversaryService.saveAnniversary(openid, anniversary);
        return Result.success(saved);
    }

    /**
     * 更新纪念日
     */
    @PutMapping("/update/{id}")
    public Result<Anniversary> updateAnniversary(
            @RequestHeader("Authorization") String token,
            @PathVariable Long id,
            @RequestBody AnniversaryUpdateRequest request) {

        // 手动校验
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            return Result.badRequest("标题不能为空");
        }
        if (request.getDate() == null) {
            return Result.badRequest("日期不能为空");
        }

        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));

        Anniversary anniversary = new Anniversary();
        anniversary.setId(id);
        anniversary.setTitle(request.getTitle());
        anniversary.setDate(request.getDate());
        anniversary.setType(request.getType());
        anniversary.setIsRepeat(request.getIsRepeat());
        anniversary.setRemindBefore(request.getRemindBefore());
        anniversary.setIcon(request.getIcon());
        anniversary.setDesc(request.getDesc());

        Anniversary updated = anniversaryService.saveAnniversary(openid, anniversary);
        return Result.success(updated);
    }

    /**
     * 删除纪念日
     */
    @DeleteMapping("/delete/{id}")
    public Result<Void> deleteAnniversary(
            @RequestHeader("Authorization") String token,
            @PathVariable Long id) {
        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        anniversaryService.deleteAnniversary(openid, id);
        return Result.success();
    }

    /**
     * 批量删除纪念日
     */
    @DeleteMapping("/batch-delete")
    public Result<Void> batchDeleteAnniversaries(
            @RequestHeader("Authorization") String token,
            @RequestBody BatchDeleteRequest request) {

        // 手动校验
        if (request.getIds() == null || request.getIds().isEmpty()) {
            return Result.badRequest("请选择要删除的纪念日");
        }

        String openid = jwtUtils.getOpenidFromToken(token.replace("Bearer ", ""));
        anniversaryService.batchDeleteAnniversaries(openid, request.getIds());
        return Result.success();
    }

    // ==================== 请求DTO ====================

    @lombok.Data
    public static class AnniversaryCreateRequest {
        private String title;
        private LocalDate date;
        private String type;
        private Integer isRepeat;
        private Integer remindBefore;
        private String icon;
        private String desc;
    }

    @lombok.Data
    public static class AnniversaryUpdateRequest {
        private String title;
        private LocalDate date;
        private String type;
        private Integer isRepeat;
        private Integer remindBefore;
        private String icon;
        private String desc;
    }

    @lombok.Data
    public static class BatchDeleteRequest {
        private List<Long> ids;
    }
}