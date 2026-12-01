package com.example.internship_system.controller;

import com.example.internship_system.common.Result;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@CrossOrigin
@RestController
@RequestMapping("/file")
public class FileController {

    // 文件保存到 D 盘的 uploads 文件夹
    private static final String UPLOAD_DIR = "D:\\uploads\\";

    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return Result.error("请选择文件");

        try {
            // 1. 确保文件夹存在
            File dir = new File(UPLOAD_DIR);
            if (!dir.exists()) dir.mkdirs();

            // 2. 给文件重新命名，防重名 (UUID + 原后缀)
            String originalName = file.getOriginalFilename();
            String suffix = originalName.substring(originalName.lastIndexOf("."));
            String newFileName = UUID.randomUUID().toString() + suffix;

            // 3. 保存文件
            File dest = new File(UPLOAD_DIR + newFileName);
            file.transferTo(dest);

            // 4. 返回文件访问路径
            return Result.success("/file/download/" + newFileName);
        } catch (IOException e) {
            return Result.error("文件上传失败");
        }
    }
}