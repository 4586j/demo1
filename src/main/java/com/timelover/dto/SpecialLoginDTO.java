package com.timelover.dto;

import lombok.Data;

/**
 * 特殊登录请求DTO（绕过微信授权，仅用于SSL证书问题临时解决）
 */
@Data
public class SpecialLoginDTO {

    /**
     * 用户的微信openid
     */
    private String openid;

    /**
     * 用户名（可选，用于二次校验）
     */
    private String username;

    /**
     * 简单共享密钥，防止接口被随意调用
     */
    private String secretKey;
}