package com.example.internship_system.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 文件超过 Spring 框架配置的上限（spring.servlet.multipart.max-file-size）
     * 这个异常在进入 Controller 之前就抛出了，所以在这里统一转成友好提示
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<String> handleMaxSize(MaxUploadSizeExceededException e) {
        log.warn("文件超过大小限制：{}", e.getMessage());
        return Result.error("文件过大，单个文件不能超过 10MB，请压缩后重新上传");
    }

    @ExceptionHandler(MultipartException.class)
    public Result<String> handleMultipart(MultipartException e) {
        log.warn("文件上传异常：{}", e.getMessage());
        return Result.error("文件上传失败，请检查文件大小和格式");
    }

    @ExceptionHandler(Exception.class)
    public Result<String> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error("系统异常：" + e.getMessage());
    }
}
