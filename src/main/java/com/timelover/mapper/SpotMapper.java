package com.timelover.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.timelover.entity.Spot;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface SpotMapper extends BaseMapper<Spot> {

    /**
     * 查询情侣的所有打卡地点
     */
    @Select("SELECT * FROM spot " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 " +
            "ORDER BY visited_at DESC, created_at DESC")
    List<Spot> selectByCoupleId(@Param("coupleId") Long coupleId);

    /**
     * 按城市分组统计打卡数量
     */
    @Select("SELECT SUBSTRING_INDEX(address, '市', 1) as city, COUNT(*) as count " +
            "FROM spot " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 AND address IS NOT NULL " +
            "GROUP BY city " +
            "ORDER BY count DESC")
    List<Map<String, Object>> countByCity(@Param("coupleId") Long coupleId);

    /**
     * 查询附近的打卡地点（基于经纬度）
     */
    @Select("SELECT *, " +
            "(6371 * acos(cos(radians(#{latitude})) * cos(radians(latitude)) * " +
            "cos(radians(longitude) - radians(#{longitude})) + " +
            "sin(radians(#{latitude})) * sin(radians(latitude)))) AS distance " +
            "FROM spot " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 " +
            "HAVING distance < #{radius} " +
            "ORDER BY distance")
    List<Spot> selectNearby(@Param("coupleId") Long coupleId,
                            @Param("latitude") Double latitude,
                            @Param("longitude") Double longitude,
                            @Param("radius") Double radius);

    /**
     * 插入打卡地点
     */
    @Insert("INSERT INTO spot (couple_id, name, address, latitude, longitude, icon, note, visited_at, created_at) " +
            "VALUES (#{coupleId}, #{name}, #{address}, #{latitude}, #{longitude}, #{icon}, #{note}, #{visitedAt}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSpot(Spot spot);

    /**
     * 更新打卡地点
     */
    @Update("UPDATE spot SET name = #{name}, address = #{address}, " +
            "latitude = #{latitude}, longitude = #{longitude}, icon = #{icon}, " +
            "note = #{note}, visited_at = #{visitedAt}, updated_at = NOW() " +
            "WHERE id = #{id} AND couple_id = #{coupleId}")
    int updateSpot(Spot spot);

    /**
     * 删除打卡地点
     */
    @Update("UPDATE spot SET deleted = 1, updated_at = NOW() " +
            "WHERE id = #{id} AND couple_id = #{coupleId}")
    int deleteSpot(@Param("id") Long id, @Param("coupleId") Long coupleId);

    /**
     * 检查是否已打卡该地点（基于经纬度附近）
     */
    @Select("SELECT COUNT(*) FROM spot " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 " +
            "AND ABS(latitude - #{latitude}) < 0.001 " +
            "AND ABS(longitude - #{longitude}) < 0.001")
    int checkExists(@Param("coupleId") Long coupleId,
                    @Param("latitude") Double latitude,
                    @Param("longitude") Double longitude);

    /**
     * 获取最近打卡记录
     */
    @Select("SELECT * FROM spot " +
            "WHERE couple_id = #{coupleId} AND deleted = 0 " +
            "ORDER BY visited_at DESC LIMIT #{limit}")
    List<Spot> selectRecentSpots(@Param("coupleId") Long coupleId,
                                 @Param("limit") int limit);
}