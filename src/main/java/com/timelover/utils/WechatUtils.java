package com.timelover.utils;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WechatUtils {

    @Value("${wechat.appid}")
    private String appid;

    @Value("${wechat.secret}")
    private String secret;

    private static final String CODE2SESSION_URL =
            "https://api.weixin.qq.com/sns/jscode2session?appid={}&secret={}&js_code={}&grant_type=authorization_code";

    /**
     * 通过code换取openid和session_key
     */
    public JSONObject code2Session(String code) {
        String url = StrUtil.format(CODE2SESSION_URL, appid, secret, code);
        String result = HttpUtil.get(url);
        log.info("微信登录返回: {}", result);
        return JSONUtil.parseObj(result);
    }
}