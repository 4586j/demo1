package com.timelover.controller;

import com.timelover.config.UploadProperties;
import com.timelover.utils.FileUploadUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文件上传控制器
 */
@Slf4j
@RestController
@RequestMapping("/upload")
@RequiredArgsConstructor
public class UploadController {

    private final FileUploadUtils fileUploadUtils;
    private final UploadProperties uploadProperties;

    /**
     * 上传时光轴图片
     */
    @PostMapping("/moment")
    public ResponseEntity<Map<String, Object>> uploadMomentImage(
            @RequestParam("file") MultipartFile file) {
        return handleUpload(file, uploadProperties.getSubDirs().getMoment());
    }

    /**
     * 批量上传时光轴图片
     */
    @PostMapping("/moment/batch")
    public ResponseEntity<Map<String, Object>> uploadMomentImages(
            @RequestParam("files") List<MultipartFile> files) {
        return handleBatchUpload(files, uploadProperties.getSubDirs().getMoment());
    }

    /**
     * 上传头像
     */
    @PostMapping("/avatar")
    public ResponseEntity<Map<String, Object>> uploadAvatar(
            @RequestParam("file") MultipartFile file) {
        return handleUpload(file, uploadProperties.getSubDirs().getAvatar());
    }

    /**
     * 处理单文件上传
     */
    private ResponseEntity<Map<String, Object>> handleUpload(MultipartFile file, String subDir) {
        Map<String, Object> result = new HashMap<>();

        try {
            String url = fileUploadUtils.uploadImage(file, subDir);

            result.put("code", 200);
            result.put("message", "上传成功");
            result.put("data", url);

            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException e) {
            log.warn("文件校验失败: {}", e.getMessage());
            result.put("code", 400);
            result.put("message", e.getMessage());
            result.put("data", null);
            return ResponseEntity.badRequest().body(result);

        } catch (Exception e) {
            log.error("文件上传失败", e);
            result.put("code", 500);
            result.put("message", "上传失败: " + e.getMessage());
            result.put("data", null);
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 处理批量上传
     */
    private ResponseEntity<Map<String, Object>> handleBatchUpload(List<MultipartFile> files, String subDir) {
        Map<String, Object> result = new HashMap<>();

        try {
            List<String> urls = fileUploadUtils.uploadImages(files, subDir);

            result.put("code", 200);
            result.put("message", "上传成功");
            result.put("data", urls);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            log.error("批量文件上传失败", e);
            result.put("code", 500);
            result.put("message", "上传失败: " + e.getMessage());
            result.put("data", null);
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 删除文件
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Map<String, Object>> deleteFile(@RequestParam("url") String fileUrl) {
        Map<String, Object> result = new HashMap<>();

        try {
            boolean deleted = fileUploadUtils.deleteFile(fileUrl);

            result.put("code", 200);
            result.put("message", deleted ? "删除成功" : "文件不存在");
            result.put("data", deleted);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            log.error("删除文件失败", e);
            result.put("code", 500);
            result.put("message", "删除失败: " + e.getMessage());
            result.put("data", false);
            return ResponseEntity.internalServerError().body(result);
        }
    }
}