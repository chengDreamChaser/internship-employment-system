package com.example.internship_system.controller;

import com.example.internship_system.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 文件上传 / 下载。
 * <p>
 * 存放位置由配置项 {@code file.upload-dir} 决定，默认 {@code D:/uploads}。
 * 按「业务类型 / 年 / 月」分目录，例如：
 * D:/uploads/internship/2026/12/xxxxxxxx-实习证明.pdf
 * <p>
 * 上传成功后返回相对路径，前端把它存到实习/就业记录的 attachment 字段。
 */
@Slf4j
@CrossOrigin
@RestController
@RequestMapping("/file")
public class FileController {

    /** 上传根目录，可在 application.properties 中用 file.upload-dir 覆盖 */
    @Value("${file.upload-dir:D:/uploads}")
    private String uploadDir;

    /** 单个文件大小上限（MB） */
    @Value("${file.max-size-mb:10}")
    private long maxSizeMb;

    /** 允许的扩展名 */
    private static final Set<String> ALLOWED_EXT = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "jpg", "jpeg", "png", "zip", "rar"
    );

    /** 允许的业务目录，防止路径穿越 */
    private static final Set<String> ALLOWED_BIZ = Set.of("internship", "employment", "resume", "other");

    /**
     * 上传文件
     *
     * @param file 文件
     * @param biz  业务类型：internship / employment / resume / other
     */
    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "other") String biz) {

        if (file == null || file.isEmpty()) {
            return Result.error("请选择要上传的文件");
        }
        // 1. 业务目录合法性
        String business = ALLOWED_BIZ.contains(biz) ? biz : "other";

        // 2. 大小校验（前端已拦一次，后端再校验一次，防止绕过）
        long size = file.getSize();
        long maxBytes = maxSizeMb * 1024 * 1024;
        if (size > maxBytes) {
            return Result.error("文件不能超过 " + maxSizeMb + "MB，当前 " + String.format("%.1f", size / 1024.0 / 1024.0) + "MB");
        }

        // 3. 扩展名校验
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            return Result.error("文件名不合法");
        }
        // 只取文件名部分，防止 ../ 路径穿越
        originalName = new File(originalName.replace("\\", "/")).getName();
        String ext = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0) {
            ext = originalName.substring(dot + 1).toLowerCase();
        }
        if (ext.isEmpty() || !ALLOWED_EXT.contains(ext)) {
            return Result.error("不支持的文件类型，仅允许：" + String.join("、", new TreeSet<>(ALLOWED_EXT)));
        }

        try {
            // 4. 按 业务/年/月 建目录
            String relativeDir = business + "/" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
            File dir = new File(uploadDir, relativeDir);
            if (!dir.exists() && !dir.mkdirs()) {
                return Result.error("创建上传目录失败：" + dir.getAbsolutePath());
            }

            // 5. 生成唯一文件名，保留原文件名便于老师识别
            String safeOriginal = originalName.replaceAll("[\\\\/:*?\"<>|]", "_");
            String savedName = UUID.randomUUID().toString().replace("-", "").substring(0, 12)
                    + "_" + safeOriginal;
            File dest = new File(dir, savedName);
            file.transferTo(dest);

            // 6. 返回相对路径（存数据库用这个）
            String relativePath = relativeDir + "/" + savedName;
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("path", relativePath);                      // 存数据库
            data.put("url", "/file/download?path=" + URLEncoder.encode(relativePath, StandardCharsets.UTF_8)); // 访问用
            data.put("name", originalName);                      // 原始文件名
            data.put("size", size);                              // 字节
            data.put("sizeText", formatSize(size));              // 人类可读
            data.put("uploadTime", java.time.LocalDateTime.now().toString());

            log.info("文件上传成功：{}（{}），业务：{}", dest.getAbsolutePath(), formatSize(size), business);
            return Result.success(data);
        } catch (IOException e) {
            log.error("文件上传失败", e);
            return Result.error("文件上传失败：" + e.getMessage());
        }
    }

    /**
     * 下载 / 预览文件
     *
     * @param path 上传时返回的相对路径，如 internship/2026/12/abc_实习证明.pdf
     */
    @GetMapping("/download")
    public ResponseEntity<Resource> download(@RequestParam String path) {
        File file = resolveSafeFile(path);
        if (file == null || !file.exists() || !file.isFile()) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new FileSystemResource(file);
        // 显示名：去掉前面的 12 位随机前缀
        String displayName = file.getName();
        int idx = displayName.indexOf('_');
        if (idx > 0) {
            displayName = displayName.substring(idx + 1);
        }
        String encoded = URLEncoder.encode(displayName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment;filename*=utf-8''" + encoded)
                .body(resource);
    }

    /**
     * 删除文件（学生撤回记录时可选调用）
     */
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String path) {
        File file = resolveSafeFile(path);
        if (file == null || !file.exists()) {
            return Result.error("文件不存在");
        }
        return file.delete() ? Result.success("已删除") : Result.error("删除失败");
    }

    /**
     * 把相对路径解析为 uploadDir 下的真实文件，并阻止路径穿越
     */
    private File resolveSafeFile(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String normalized = path.replace("\\", "/");
        if (normalized.contains("..")) {
            return null;
        }
        File base = new File(uploadDir).getAbsoluteFile();
        File target = new File(base, normalized).getAbsoluteFile();
        // 必须仍在 uploadDir 之内
        if (!target.getPath().startsWith(base.getPath() + File.separator)) {
            return null;
        }
        return target;
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / 1024.0 / 1024.0);
    }
}
