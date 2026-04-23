package com.timelover.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.timelover.entity.Anniversary;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface AnniversaryMapper extends BaseMapper<Anniversary> {

    /**
     * 查询情侣的所有纪念日
     */
    @Select("SELECT * FROM anniversary " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 " +
            "ORDER BY " +
            "CASE type " +
            "  WHEN 'solar' THEN 1 " +
            "  WHEN 'lunar' THEN 2 " +
            "END, " +
            "MONTH(date), DAY(date)")
    List<Anniversary> selectByCoupleId(@Param("coupleId") Long coupleId);

    /**
     * 根据ID查询纪念日
     */
    @Select("SELECT * FROM anniversary WHERE id = #{id} AND deleted = 0")
    Anniversary selectById(@Param("id") Long id);

    /**
     * 查询即将到来的纪念日（N天内）
     */
    @Select("SELECT * FROM anniversary " +
            "WHERE couple_id = #{coupleId} " +
            "AND deleted = 0 " +
            "AND type = 'solar' " +
            "AND DATEDIFF(DATE(CONCAT(YEAR(CURDATE()), '-', MONTH(date), '-', DAY(date))), CURDATE()) " +
            "BETWEEN 0 AND #{days}")
    List<Anniversary> selectUpcomingSolar(@Param("coupleId") Long coupleId,
                                          @Param("days") int days);

    /**
     * 查询指定月份的纪念日
     */
    @Select("SELECT * FROM anniversary " +
            "WHERE couple_id = #{coupleId} " +
            "AND deleted = 0 " +
            "AND MONTH(date) = #{month} " +
            "ORDER BY DAY(date)")
    List<Anniversary> selectByMonth(@Param("coupleId") Long coupleId,
                                    @Param("month") int month);

    /**
     * 插入纪念日
     */
    @Insert("INSERT INTO anniversary (couple_id, title, date, type, is_repeat, " +
            "remind_before, icon, `desc`, created_at) " +
            "VALUES (#{coupleId}, #{title}, #{date}, #{type}, #{isRepeat}, " +
            "#{remindBefore}, #{icon}, #{desc}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertAnniversary(Anniversary anniversary);

    /**
     * 更新纪念日
     */
    @Update("UPDATE anniversary SET title = #{title}, date = #{date}, type = #{type}, " +
            "is_repeat = #{isRepeat}, remind_before = #{remindBefore}, icon = #{icon}, " +
            "`desc` = #{desc}, updated_at = NOW() " +
            "WHERE id = #{id} AND couple_id = #{coupleId} AND deleted = 0")
    int updateAnniversary(Anniversary anniversary);

    /**
     * 删除纪念日（逻辑删除）
     */
    @Update("UPDATE anniversary SET deleted = 1, updated_at = NOW() " +
            "WHERE id = #{id} AND couple_id = #{coupleId}")
    int deleteAnniversary(@Param("id") Long id, @Param("coupleId") Long coupleId);

    /**
     * 批量删除纪念日
     */
    @Update("<script>" +
            "UPDATE anniversary SET deleted = 1, updated_at = NOW() " +
            "WHERE couple_id = #{coupleId} AND id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    int batchDeleteAnniversary(@Param("coupleId") Long coupleId,
                               @Param("ids") List<Long> ids);

    /**
     * 统计纪念日数量
     */
    @Select("SELECT COUNT(*) FROM anniversary WHERE couple_id = #{coupleId} AND deleted = 0")
    int countByCoupleId(@Param("coupleId") Long coupleId);

    /**
     * 查询需要提醒的纪念日
     */
    @Select("SELECT * FROM anniversary " +
            "WHERE deleted = 0 " +
            "AND type = 'solar' " +
            "AND DATEDIFF(DATE(CONCAT(YEAR(CURDATE()), '-', MONTH(date), '-', DAY(date))), CURDATE()) " +
            "= #{remindDays}")
    List<Anniversary> selectNeedRemind(@Param("remindDays") int remindDays);
}