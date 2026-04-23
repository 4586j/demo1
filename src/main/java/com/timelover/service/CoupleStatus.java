package com.timelover.service;

/**
 * 认证服务
 * 处理用户登录、注册、情侣绑定等业务
 */
public interface CoupleStatus {
    Integer INACTIVE = 0; // 未生效/初始状态
    Integer ACTIVE = 1;   // 已生效
}
