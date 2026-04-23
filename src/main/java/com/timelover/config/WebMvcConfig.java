package com.timelover.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;  // 添加这个导入
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 */
@Slf4j  // 添加这个注解
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final UploadProperties uploadProperties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 配置静态资源映射，使上传的图片可以通过 URL 访问
        String resourceLocation = "file:" + uploadProperties.getBasePath();
        if (!resourceLocation.endsWith("/")) {
            resourceLocation += "/";
        }

        registry.addResourceHandler(uploadProperties.getUrlPrefix() + "**")
                .addResourceLocations(resourceLocation)
                .setCachePeriod(3600); // 缓存1小时

        log.info("静态资源映射: {} -> {}", uploadProperties.getUrlPrefix() + "**", resourceLocation);
    }
}