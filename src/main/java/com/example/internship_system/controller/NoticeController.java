package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Notice;
import com.example.internship_system.service.NoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@CrossOrigin
@RestController
@RequestMapping("/notice")
public class NoticeController {

    @Autowired
    private NoticeService noticeService;

    // 获取公告列表
    @GetMapping("/list")
    public Result<List<Notice>> list() {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Notice::getCreateTime);
        return Result.success(noticeService.list(wrapper));
    }

    // 发布公告
    @PostMapping("/add")
    public Result<String> add(@RequestBody Notice notice) {
        notice.setCreateTime(LocalDateTime.now());
        boolean success = noticeService.save(notice);
        return success ? Result.success("发布成功") : Result.error("发布失败");
    }

    // 删除公告
    @DeleteMapping("/delete/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = noticeService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }
}