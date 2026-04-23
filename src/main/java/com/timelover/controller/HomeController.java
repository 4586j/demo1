package com.timelover.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.util.StreamUtils;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@RestController
public class HomeController {

    // 处理根路径，返回HTML页面
    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return """
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>时光恋人 - 后端服务</title>
                <style>
                    * { margin: 0; padding: 0; box-sizing: border-box; }
                    body {
                        font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                        min-height: 100vh;
                        display: flex;
                        justify-content: center;
                        align-items: center;
                        color: #fff;
                    }
                    .container {
                        background: rgba(255, 255, 255, 0.1);
                        backdrop-filter: blur(10px);
                        padding: 40px;
                        border-radius: 20px;
                        text-align: center;
                        max-width: 600px;
                        width: 90%;
                        box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
                    }
                    h1 {
                        font-size: 2.5rem;
                        margin-bottom: 20px;
                        text-shadow: 2px 2px 4px rgba(0,0,0,0.3);
                    }
                    .status {
                        background: rgba(46, 204, 113, 0.2);
                        border: 2px solid #2ecc71;
                        padding: 15px;
                        border-radius: 10px;
                        margin: 20px 0;
                    }
                    .info-grid {
                        display: grid;
                        grid-template-columns: 1fr 1fr;
                        gap: 15px;
                        margin: 25px 0;
                    }
                    .info-card {
                        background: rgba(255, 255, 255, 0.1);
                        padding: 15px;
                        border-radius: 10px;
                    }
                    .endpoint {
                        background: rgba(52, 152, 219, 0.2);
                        border-left: 4px solid #3498db;
                        padding: 12px;
                        margin: 10px 0;
                        text-align: left;
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <h1>时光恋人 后端服务</h1>
                    <p>当前状态：后端应用已启动并运行中</p>

                    <div class="status">
                        ✅ 服务运行正常
                    </div>

                    <div class="info-grid">
                        <div class="info-card">
                            <h3>📅 服务信息</h3>
                            <p>启动时间: """ + new java.util.Date() + """
                            </p>
                            <p>版本: v1.0.0</p>
                        </div>
                        <div class="info-card">
                            <h3>🔧 技术栈</h3>
                            <p>Spring Boot 2.7.18</p>
                            <p>Tomcat 9.0.98</p>
                        </div>
                    </div>

                    <h3>🛠️ 可用端点</h3>
                    <div class="endpoint">GET <code>/api/auth/user/info</code> - 用户信息</div>
                    <div class="endpoint">GET <code>/actuator/health</code> - 健康检查</div>

                    <div style="margin-top: 30px; color: rgba(255,255,255,0.8); font-size: 0.9em;">
                        <p>小程序接口已就绪，可以正常访问</p>
                    </div>
                </div>
            </body>
            </html>
            """;
    }

    // 服务健康检查端点
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> healthInfo = new HashMap<>();
        healthInfo.put("status", "UP");
        healthInfo.put("timestamp", new java.util.Date());
        healthInfo.put("service", "TimeLover Backend");
        healthInfo.put("version", "1.0.0");
        return ResponseEntity.ok(healthInfo);
    }

    // 返回服务信息
    @GetMapping("/api/info")
    public ResponseEntity<Map<String, Object>> getServiceInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("service", "TimeLover");
        info.put("version", "1.0.0");
        info.put("description", "时光恋人 - 情侣记录应用");
        info.put("status", "running");
        info.put("uptime", "服务器正常运行中");
        return ResponseEntity.ok(info);
    }
}