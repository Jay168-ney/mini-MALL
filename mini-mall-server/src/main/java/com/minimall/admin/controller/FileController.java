package com.minimall.admin.controller;

import com.minimall.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/admin")
public class FileController {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB
    // Note: SVG is intentionally excluded — serving it as-is from /uploads enables
    // stored XSS (script inside SVG executes in the product/review page origin).
    private static final Set<String> ALLOWED_EXT = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/gif", "image/webp");

    @PostMapping("/upload")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.fail(400, "文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            return Result.fail(400, "文件大小不能超过 5MB");
        }
        String contentType = file.getContentType();
        if (contentType != null && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            return Result.fail(400, "仅支持 JPG/PNG/GIF/WEBP 图片");
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf(".")).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED_EXT.contains(ext)) {
            return Result.fail(400, "仅支持 JPG/PNG/GIF/WEBP 图片");
        }
        String filename = UUID.randomUUID().toString().replace("-", "") + ext;

        try {
            Path dir = Paths.get(uploadDir);
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            String url = "/uploads/" + filename;
            log.info("File uploaded: {} -> {}", originalName, url);
            return Result.ok(Map.of("url", url, "name", originalName));
        } catch (IOException e) {
            log.error("Upload failed", e);
            return Result.fail("上传失败");
        }
    }

    @DeleteMapping("/upload")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<?> delete(@RequestParam String url) {
        try {
            // Use only the filename portion after the last "/uploads/"
            int idx = url.lastIndexOf("/uploads/");
            if (idx < 0) {
                return Result.fail(400, "无效的文件路径");
            }
            String filename = url.substring(idx + "/uploads/".length());
            // Reject path traversal
            if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
                return Result.fail(400, "无效的文件名");
            }
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path file = dir.resolve(filename).normalize();
            if (!file.startsWith(dir)) {
                return Result.fail(400, "无效的文件路径");
            }
            Files.deleteIfExists(file);
            return Result.ok();
        } catch (IOException e) {
            log.error("Delete file failed", e);
            return Result.fail("删除失败");
        }
    }
}
