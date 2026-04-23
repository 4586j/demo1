package com.timelover.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 文件上传配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    /**
     * 上传文件存储的基础路径
     */
    private String basePath;

    /**
     * 图片访问的 URL 前缀
     */
    private String urlPrefix;

    /**
     * 允许的图片类型
     */
    private List<String> allowedImageTypes;

    /**
     * 图片子目录配置
     */
    private SubDirs subDirs = new SubDirs();

    @Data
    public static class SubDirs {
        private String moment = "moment/";
        private String avatar = "avatar/";
        private String cover = "cover/";
    }

    /**
     * 获取完整的上传路径
     */
    public String getFullPath(String subDir) {
        String path = basePath;
        if (!path.endsWith("/") && !path.endsWith("\\")) {
            path += "/";
        }
        return path + subDir;
    }

    /**
     * 获取访问 URL
     */
    public String getAccessUrl(String subDir, String fileName) {
        String prefix = urlPrefix;
        if (!prefix.endsWith("/")) {
            prefix += "/";
        }
        return prefix + subDir + fileName;
    }
}