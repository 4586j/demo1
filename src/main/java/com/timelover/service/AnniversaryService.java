package com.timelover.service;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.timelover.entity.Anniversary;
import com.timelover.entity.Couple;
import com.timelover.entity.User;
import com.timelover.mapper.AnniversaryMapper;
import com.timelover.mapper.CoupleMapper;
import com.timelover.mapper.UserMapper;
import com.timelover.utils.LunarUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnniversaryService {

    private final AnniversaryMapper anniversaryMapper;
    private final CoupleMapper coupleMapper;
    private final UserMapper userMapper;
    private final LunarUtils lunarUtils;

    /**
     * 获取纪念日倒计时列表
     */
    public List<Map<String, Object>> getCountdownList(String openid) {
        // 1. 获取用户的情侣ID
        User user = userMapper.selectByOpenid(openid);
        if (user == null || user.getCoupleId() == null) {
            return Collections.emptyList();
        }

        Long coupleId = user.getCoupleId();
        List<Anniversary> anniversaries = anniversaryMapper.selectByCoupleId(coupleId);

        if (anniversaries.isEmpty()) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (Anniversary ann : anniversaries) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", ann.getId());
            item.put("title", ann.getTitle());
            item.put("icon", ann.getIcon() != null ? ann.getIcon() : "📅");
            item.put("date", ann.getDate());
            item.put("type", ann.getType());
            item.put("isRepeat", ann.getIsRepeat());
            item.put("desc", ann.getDesc());

            long days = calculateDays(ann, today);
            item.put("days", Math.abs(days));

            // 判断是正计时还是倒计时
            if ("solar".equals(ann.getType())) {
                LocalDate annDate = ann.getDate();
                if (annDate.isBefore(today) && ann.getIsRepeat() == 1) {
                    item.put("countType", "elapsed");
                    item.put("days", ChronoUnit.DAYS.between(annDate, today));
                } else {
                    item.put("countType", days >= 0 ? "countdown" : "elapsed");
                }
            } else {
                item.put("countType", days >= 0 ? "countdown" : "elapsed");
            }

            // 计算下次日期
            if (ann.getIsRepeat() == 1) {
                item.put("nextDate", calculateNextDate(ann, today));
            }

            result.add(item);
        }

        // 按倒计时天数排序
        result.sort(Comparator.comparingLong(m -> Math.abs((Long) m.get("days"))));

        return result;
    }

    /**
     * 获取即将到来的纪念日
     */
    public List<Map<String, Object>> getUpcomingAnniversaries(String openid, int days) {
        User user = userMapper.selectByOpenid(openid);
        if (user == null || user.getCoupleId() == null) {
            return Collections.emptyList();
        }

        List<Anniversary> anniversaries = anniversaryMapper.selectUpcomingSolar(user.getCoupleId(), days);

        return anniversaries.stream().map(ann -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", ann.getId());
            item.put("title", ann.getTitle());
            item.put("icon", ann.getIcon());
            item.put("date", ann.getDate());
            item.put("daysLeft", calculateDays(ann, LocalDate.now()));
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 获取指定月份的纪念日
     */
    public List<Anniversary> getAnniversariesByMonth(String openid, int month) {
        User user = userMapper.selectByOpenid(openid);
        if (user == null || user.getCoupleId() == null) {
            return Collections.emptyList();
        }

        return anniversaryMapper.selectByMonth(user.getCoupleId(), month);
    }

    /**
     * 创建或更新纪念日
     */
    @Transactional
    public Anniversary saveAnniversary(String openid, Anniversary anniversary) {
        // 1. 获取用户的情侣ID
        User user = userMapper.selectByOpenid(openid);
        if (user == null || user.getCoupleId() == null) {
            throw new RuntimeException("您还未绑定情侣关系");
        }

        anniversary.setCoupleId(user.getCoupleId());

        if (anniversary.getId() == null) {
            // 新增
            anniversaryMapper.insertAnniversary(anniversary);
            log.info("新增纪念日: coupleId={}, id={}, title={}",
                    user.getCoupleId(), anniversary.getId(), anniversary.getTitle());
        } else {
            // 验证权限
            Anniversary existAnn = anniversaryMapper.selectById(anniversary.getId());
            if (existAnn == null || !existAnn.getCoupleId().equals(user.getCoupleId())) {
                throw new RuntimeException("无权操作该纪念日");
            }

            // 更新
            anniversaryMapper.updateAnniversary(anniversary);
            log.info("更新纪念日: id={}, title={}", anniversary.getId(), anniversary.getTitle());
        }

        return anniversary;
    }

    /**
     * 删除纪念日
     */
    @Transactional
    public void deleteAnniversary(String openid, Long anniversaryId) {
        User user = userMapper.selectByOpenid(openid);
        if (user == null || user.getCoupleId() == null) {
            throw new RuntimeException("您还未绑定情侣关系");
        }

        Anniversary anniversary = anniversaryMapper.selectById(anniversaryId);
        if (anniversary == null) {
            throw new RuntimeException("纪念日不存在");
        }

        if (!anniversary.getCoupleId().equals(user.getCoupleId())) {
            throw new RuntimeException("无权删除该纪念日");
        }

        int result = anniversaryMapper.deleteAnniversary(anniversaryId, user.getCoupleId());
        if (result > 0) {
            log.info("删除纪念日: id={}, coupleId={}", anniversaryId, user.getCoupleId());
        }
    }

    /**
     * 批量删除纪念日
     */
    @Transactional
    public void batchDeleteAnniversaries(String openid, List<Long> ids) {
        User user = userMapper.selectByOpenid(openid);
        if (user == null || user.getCoupleId() == null) {
            throw new RuntimeException("您还未绑定情侣关系");
        }

        anniversaryMapper.batchDeleteAnniversary(user.getCoupleId(), ids);
        log.info("批量删除纪念日: coupleId={}, count={}", user.getCoupleId(), ids.size());
    }

    /**
     * 获取纪念日详情
     */
    public Map<String, Object> getAnniversaryDetail(String openid, Long anniversaryId) {
        User user = userMapper.selectByOpenid(openid);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        Anniversary anniversary = anniversaryMapper.selectById(anniversaryId);
        if (anniversary == null) {
            throw new RuntimeException("纪念日不存在");
        }

        // 检查权限
        if (user.getCoupleId() == null || !user.getCoupleId().equals(anniversary.getCoupleId())) {
            throw new RuntimeException("无权查看该纪念日");
        }

        Map<String, Object> detail = new HashMap<>();
        detail.put("id", anniversary.getId());
        detail.put("title", anniversary.getTitle());
        detail.put("date", anniversary.getDate());
        detail.put("type", anniversary.getType());
        detail.put("isRepeat", anniversary.getIsRepeat());
        detail.put("remindBefore", anniversary.getRemindBefore());
        detail.put("icon", anniversary.getIcon());
        detail.put("desc", anniversary.getDesc());
        detail.put("createdAt", anniversary.getCreatedAt());

        // 计算倒计时
        LocalDate today = LocalDate.now();
        long days = calculateDays(anniversary, today);
        detail.put("daysLeft", Math.abs(days));
        detail.put("countType", days >= 0 ? "countdown" : "elapsed");

        return detail;
    }

    /**
     * 获取纪念日统计信息
     */
    public Map<String, Object> getStatistics(String openid) {
        User user = userMapper.selectByOpenid(openid);
        if (user == null || user.getCoupleId() == null) {
            return Collections.emptyMap();
        }

        Map<String, Object> stats = new HashMap<>();

        // 总纪念日数量
        int total = anniversaryMapper.countByCoupleId(user.getCoupleId());
        stats.put("total", total);

        // 即将到来的纪念日（30天内）
        List<Anniversary> upcoming = anniversaryMapper.selectUpcomingSolar(user.getCoupleId(), 30);
        stats.put("upcoming", upcoming.size());

        // 本月纪念日
        int currentMonth = LocalDate.now().getMonthValue();
        List<Anniversary> thisMonth = anniversaryMapper.selectByMonth(user.getCoupleId(), currentMonth);
        stats.put("thisMonth", thisMonth.size());

        return stats;
    }

    /**
     * 计算天数
     */
    private long calculateDays(Anniversary ann, LocalDate today) {
        if ("solar".equals(ann.getType())) {
            LocalDate targetDate = ann.getDate();

            if (ann.getIsRepeat() == 1) {
                LocalDate nextDate = targetDate.withYear(today.getYear());
                if (nextDate.isBefore(today) || nextDate.equals(today)) {
                    nextDate = nextDate.plusYears(1);
                }
                return ChronoUnit.DAYS.between(today, nextDate);
            } else {
                return ChronoUnit.DAYS.between(today, targetDate);
            }
        } else {
            // 农历计算
            String dateStr = ann.getDate().toString();
            String[] lunarParts = dateStr.split("-");
            int lunarMonth = Integer.parseInt(lunarParts[1]);
            int lunarDay = Integer.parseInt(lunarParts[2]);
            return lunarUtils.daysToNextLunarBirthday(lunarMonth, lunarDay);
        }
    }

    /**
     * 计算下次日期
     */
    private LocalDate calculateNextDate(Anniversary ann, LocalDate today) {
        if (!"solar".equals(ann.getType())) {
            return null;
        }

        LocalDate targetDate = ann.getDate();
        LocalDate nextDate = targetDate.withYear(today.getYear());

        if (nextDate.isBefore(today) || nextDate.equals(today)) {
            nextDate = nextDate.plusYears(1);
        }

        return nextDate;
    }

    /**
     * 初始化情侣的默认纪念日
     */
    @Transactional
    public void initDefaultAnniversaries(Long coupleId, LocalDate togetherDate) {
        // 创建"在一起"纪念日
        Anniversary anniversary = new Anniversary();
        anniversary.setCoupleId(coupleId);
        anniversary.setTitle("在一起");
        anniversary.setDate(togetherDate);
        anniversary.setType("solar");
        anniversary.setIsRepeat(1);
        anniversary.setRemindBefore(3);
        anniversary.setIcon("💑");
        anniversary.setDesc("我们在一起的日子");

        anniversaryMapper.insertAnniversary(anniversary);
        log.info("初始化默认纪念日: coupleId={}, date={}", coupleId, togetherDate);
    }
}