package com.timelover.utils;

import com.timelover.config.UploadProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 文件上传工具类
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileUploadUtils {

    private final UploadProperties uploadProperties;

    /**
     * 上传图片
     * @param file 上传的文件
     * @param subDir 子目录（如：moment/）
     * @return 文件访问 URL
     */
    public String uploadImage(MultipartFile file, String subDir) throws IOException {
        // 1. 校验文件
        validateFile(file);

        // 2. 生成存储路径
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd/"));
        String fullSubDir = subDir + datePath;
        String fullPath = uploadProperties.getFullPath(fullSubDir);

        // 3. 创建目录
        Path uploadPath = Paths.get(fullPath);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // 4. 生成文件名
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String newFileName = generateFileName(extension);

        // 5. 保存文件
        Path filePath = uploadPath.resolve(newFileName);
        file.transferTo(filePath.toFile());

        log.info("文件上传成功: {}", filePath);

        // 6. 返回访问 URL
        return uploadProperties.getAccessUrl(fullSubDir, newFileName);
    }

    /**
     * 批量上传图片
     */
    public List<String> uploadImages(List<MultipartFile> files, String subDir) throws IOException {
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                String url = uploadImage(file, subDir);
                urls.add(url);
            }
        }
        return urls;
    }

    /**
     * 删除文件
     */
    public boolean deleteFile(String fileUrl) {
        try {
            // 从 URL 中提取文件路径
            String filePath = urlToFilePath(fileUrl);
            Path path = Paths.get(filePath);
            return Files.deleteIfExists(path);
        } catch (IOException e) {
            log.error("删除文件失败: {}", fileUrl, e);
            return false;
        }
    }

    /**
     * 校验文件
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }

        String contentType = file.getContentType();
        if (!uploadProperties.getAllowedImageTypes().contains(contentType)) {
            throw new IllegalArgumentException(
                    "不支持的文件类型: " + contentType + "，仅支持: " + uploadProperties.getAllowedImageTypes()
            );
        }
    }

    /**
     * 生成文件名
     */
    private String generateFileName(String extension) {
        return UUID.randomUUID().toString().replace("-", "") + "." + extension;
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename == null) {
            return "jpg";
        }
        int dotIndex = filename.lastIndexOf(".");
        if (dotIndex == -1) {
            return "jpg";
        }
        return filename.substring(dotIndex + 1).toLowerCase();
    }

    /**
     * URL 转文件路径
     */
    private String urlToFilePath(String fileUrl) {
        String urlPrefix = uploadProperties.getUrlPrefix();
        String relativePath = fileUrl.replace(urlPrefix, "");
        return uploadProperties.getBasePath() + relativePath;
    }
}