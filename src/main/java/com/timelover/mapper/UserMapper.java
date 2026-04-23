package com.timelover.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.timelover.entity.User;
import org.apache.ibatis.annotations.*;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    /**
     * 根据 openid 查询用户
     */
    @Select("SELECT * FROM user WHERE openid = #{openid} AND deleted = 0")
    User selectByOpenid(@Param("openid") String openid);

    /**
     * 根据ID查询用户
     */
    @Select("SELECT * FROM user WHERE id = #{id} AND deleted = 0")
    User selectById(@Param("id") Long id);

    /**
     * 更新用户信息
     */
    @Update("UPDATE user SET nickname = #{nickname}, avatar_url = #{avatarUrl}, " +
            "gender = #{gender}, updated_at = NOW() WHERE openid = #{openid}")
    int updateUserInfo(@Param("openid") String openid,
                       @Param("nickname") String nickname,
                       @Param("avatarUrl") String avatarUrl,
                       @Param("gender") Integer gender);

    /**
     * 绑定情侣关系
     */
    @Update("UPDATE user SET couple_id = #{coupleId}, updated_at = NOW() " +
            "WHERE openid = #{openid}")
    int bindCouple(@Param("openid") String openid, @Param("coupleId") Long coupleId);

    /**
     * 解绑情侣关系
     */
    @Update("UPDATE user SET couple_id = NULL, updated_at = NOW() " +
            "WHERE openid = #{openid}")
    int unbindCouple(@Param("openid") String openid);


    /**
     * 查询情侣的另一半信息
     */
    @Select("SELECT u.* FROM user u " +
            "WHERE u.couple_id = #{coupleId} " +
            "AND u.openid != #{openid} " +
            "AND u.deleted = 0 " +
            "LIMIT 1")
    User selectPartner(@Param("coupleId") Long coupleId, @Param("openid") String openid);

    /**
     * 统计用户数量
     */
    @Select("SELECT COUNT(*) FROM user WHERE deleted = 0")
    Long countUsers();

    /**
     * 检查用户是否已绑定情侣
     */
    @Select("SELECT COUNT(*) FROM user WHERE openid = #{openid} AND couple_id IS NOT NULL AND deleted = 0")
    int checkIsBound(@Param("openid") String openid);
}