package com.timelover.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.timelover.entity.Couple;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CoupleMapper extends BaseMapper<Couple> {

    /**
     * 根据情侣码查询情侣关系
     */
    @Select("SELECT * FROM couple WHERE couple_code = #{coupleCode} AND deleted = 0")
    Couple selectByCoupleCode(@Param("coupleCode") String coupleCode);

    /**
     * 根据ID查询情侣关系
     */
    @Select("SELECT * FROM couple WHERE id = #{id} AND deleted = 0")
    Couple selectById(@Param("id") Long id);

    /**
     * 查询情侣关系详情（包含双方信息）
     */
    @Select("SELECT c.*, " +
            "u1.id as user1_id, u1.nickname as user1_nickname, u1.avatar_url as user1_avatar, u1.gender as user1_gender, " +
            "u2.id as user2_id, u2.nickname as user2_nickname, u2.avatar_url as user2_avatar, u2.gender as user2_gender " +
            "FROM couple c " +
            "LEFT JOIN user u1 ON u1.couple_id = c.id AND u1.deleted = 0 " +
            "LEFT JOIN user u2 ON u2.couple_id = c.id AND u2.deleted = 0 AND u2.id != u1.id " +
            "WHERE c.id = #{coupleId} AND c.deleted = 0 " +
            "GROUP BY c.id")
    @Results({
            @Result(property = "id", column = "id"),
            @Result(property = "coupleCode", column = "couple_code"),
            @Result(property = "status", column = "status"),
            @Result(property = "createdAt", column = "created_at"),
            @Result(property = "updatedAt", column = "updated_at")
    })
    Couple selectCoupleDetail(@Param("coupleId") Long coupleId);

    /**
     * 根据用户openid查询其情侣信息
     */
    @Select("SELECT c.* FROM couple c " +
            "INNER JOIN user u ON u.couple_id = c.id " +
            "WHERE u.openid = #{openid} AND c.deleted = 0 AND u.deleted = 0")
    Couple selectByUserOpenid(@Param("openid") String openid);

    /**
     * 创建情侣关系
     */
    @Insert("INSERT INTO couple (couple_code, status, created_at) " +
            "VALUES (#{coupleCode}, #{status}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertCouple(Couple couple);

    /**
     * 生成唯一情侣码
     */
    @Select("SELECT CONCAT(" +
            "SUBSTRING(MD5(RAND()), 1, 4), " +
            "SUBSTRING(MD5(UUID()), 1, 4), " +
            "SUBSTRING(MD5(RAND()), 1, 4)" +
            ") as code FROM DUAL")
    String generateCoupleCode();

    /**
     * 更新情侣状态
     */
    @Update("UPDATE couple SET status = #{status}, updated_at = NOW() WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 解散情侣关系
     */
    @Update("UPDATE couple SET status = 2, updated_at = NOW() WHERE id = #{id}")
    int dissolveCouple(@Param("id") Long id);

    /**
     * 获取情侣双方信息
     */
    @Select("SELECT * FROM user WHERE couple_id = #{coupleId} AND deleted = 0")
    List<com.timelover.entity.User> selectCoupleUsers(@Param("coupleId") Long coupleId);

    /**
     * 统计有效情侣数量
     */
    @Select("SELECT COUNT(*) FROM couple WHERE status = 1 AND deleted = 0")
    Long countActiveCouples();
    @Update("UPDATE couple SET deleted = 1 WHERE id = #{coupleId}")
    int logicalDelete(@Param("coupleId") Long coupleId);
}