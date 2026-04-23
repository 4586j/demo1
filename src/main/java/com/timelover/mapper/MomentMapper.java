package com.timelover.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.timelover.entity.Moment;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface MomentMapper extends BaseMapper<Moment> {

    /**
     * 按年月查询时光轴记录（支持折叠）
     */
    @Select("SELECT id, couple_id, author_openid, content, images, location, created_at, updated_at, " +
            "DATE_FORMAT(created_at, '%Y年%m月') as month_group " +
            "FROM moment " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 " +
            "ORDER BY created_at DESC")
    @Results({
            @Result(property = "id", column = "id"),
            @Result(property = "coupleId", column = "couple_id"),
            @Result(property = "authorOpenid", column = "author_openid"),
            @Result(property = "content", column = "content"),
            @Result(property = "images", column = "images"),
            @Result(property = "location", column = "location"),
            @Result(property = "createdAt", column = "created_at"),
            @Result(property = "updatedAt", column = "updated_at")
    })
    List<Moment> selectByCoupleId(@Param("coupleId") Long coupleId);

    /**
     * 按年月分组统计
     */
    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m') as month, COUNT(*) as count " +
            "FROM moment " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 " +
            "GROUP BY DATE_FORMAT(created_at, '%Y-%m') " +
            "ORDER BY month DESC")
    List<Map<String, Object>> countByMonth(@Param("coupleId") Long coupleId);

    /**
     * 查询指定月份的记录
     */
    @Select("SELECT id, couple_id, author_openid, content, images, location, created_at, updated_at " +
            "FROM moment " +
            "WHERE couple_id = #{coupleId} " +
            "AND DATE_FORMAT(created_at, '%Y-%m') = #{month} " +
            "AND deleted = 0 " +
            "ORDER BY created_at DESC")
    @Results({
            @Result(property = "id", column = "id"),
            @Result(property = "coupleId", column = "couple_id"),
            @Result(property = "authorOpenid", column = "author_openid"),
            @Result(property = "content", column = "content"),
            @Result(property = "images", column = "images"),
            @Result(property = "location", column = "location"),
            @Result(property = "createdAt", column = "created_at"),
            @Result(property = "updatedAt", column = "updated_at")
    })
    List<Moment> selectByMonth(@Param("coupleId") Long coupleId,
                               @Param("month") String month);

    /**
     * 查询最近的N条记录
     */
    @Select("SELECT id, couple_id, author_openid, content, images, location, created_at, updated_at " +
            "FROM moment " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 " +
            "ORDER BY created_at DESC LIMIT #{limit}")
    @Results({
            @Result(property = "id", column = "id"),
            @Result(property = "coupleId", column = "couple_id"),
            @Result(property = "authorOpenid", column = "author_openid"),
            @Result(property = "content", column = "content"),
            @Result(property = "images", column = "images"),
            @Result(property = "location", column = "location"),
            @Result(property = "createdAt", column = "created_at"),
            @Result(property = "updatedAt", column = "updated_at")
    })
    List<Moment> selectRecent(@Param("coupleId") Long coupleId,
                              @Param("limit") int limit);

    /**
     * 插入时光轴记录
     */
    @Insert("INSERT INTO moment (couple_id, author_openid, content, images, location, created_at) " +
            "VALUES (#{coupleId}, #{authorOpenid}, #{content}, #{images}, #{location}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertMoment(Moment moment);

    /**
     * 更新时光轴记录
     */
    @Update("UPDATE moment SET content = #{content}, images = #{images}, " +
            "location = #{location}, updated_at = NOW() " +
            "WHERE id = #{id} AND author_openid = #{authorOpenid}")
    int updateMoment(Moment moment);

    /**
     * 删除时光轴记录（软删除）
     */
    @Update("UPDATE moment SET deleted = 1, updated_at = NOW() " +
            "WHERE id = #{id} AND couple_id = #{coupleId}")
    int softDelete(@Param("id") Long id, @Param("coupleId") Long coupleId);

    /**
     * 搜索时光轴内容
     */
    @Select("SELECT id, couple_id, author_openid, content, images, location, created_at, updated_at " +
            "FROM moment " +
            "WHERE couple_id = #{coupleId} " +
            "AND content LIKE CONCAT('%', #{keyword}, '%') " +
            "AND deleted = 0 " +
            "ORDER BY created_at DESC")
    @Results({
            @Result(property = "id", column = "id"),
            @Result(property = "coupleId", column = "couple_id"),
            @Result(property = "authorOpenid", column = "author_openid"),
            @Result(property = "content", column = "content"),
            @Result(property = "images", column = "images"),
            @Result(property = "location", column = "location"),
            @Result(property = "createdAt", column = "created_at"),
            @Result(property = "updatedAt", column = "updated_at")
    })
    List<Moment> searchByKeyword(@Param("coupleId") Long coupleId,
                                 @Param("keyword") String keyword);
}