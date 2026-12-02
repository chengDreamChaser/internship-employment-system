package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Notice;
import com.example.internship_system.service.NoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 公告管理
 * - 管理员：分页查询、发布、修改、删除、置顶/取消置顶
 * - 学生：只能读取列表
 */
@CrossOrigin
@RestController
@RequestMapping("/notice")
public class NoticeController {

    @Autowired
    private NoticeService noticeService;

    /**
     * 分页查询（管理员）
     */
    @GetMapping("/page")
    public Result<Page<Notice>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer important) {

        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(title)) {
            wrapper.like(Notice::getTitle, title);
        }
        if (important != null) {
            wrapper.eq(Notice::getImportant, important);
        }
        // 重要公告优先，其次按时间倒序
        wrapper.orderByDesc(Notice::getImportant).orderByDesc(Notice::getCreateTime);

        Page<Notice> page = new Page<>(pageNum, pageSize);
        return Result.success(noticeService.page(page, wrapper));
    }

    /**
     * 公告列表（学生端 / 管理员端顶部展示都可用）
     * 只返回没被删除的公告，重要公告排在最前
     */
    @GetMapping("/list")
    public Result<List<Notice>> list() {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Notice::getImportant).orderByDesc(Notice::getCreateTime);
        return Result.success(noticeService.list(wrapper));
    }

    /**
     * 最新 N 条公告（学生首页轮播用）
     */
    @GetMapping("/latest")
    public Result<List<Notice>> latest(@RequestParam(defaultValue = "5") Integer limit) {
        int size = Math.min(Math.max(limit, 1), 20);
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Notice::getImportant).orderByDesc(Notice::getCreateTime)
                .last("LIMIT " + size);
        return Result.success(noticeService.list(wrapper));
    }

    /**
     * 发布公告
     */
    @PostMapping("/add")
    public Result<String> add(@RequestBody Notice notice) {
        if (!StringUtils.hasText(notice.getTitle()) || !StringUtils.hasText(notice.getContent())) {
            return Result.error("标题和内容不能为空");
        }
        if (notice.getImportant() == null) {
            notice.setImportant(0);
        }
        boolean success = noticeService.save(notice);
        return success ? Result.success("发布成功") : Result.error("发布失败");
    }

    /**
     * 修改公告
     */
    @PutMapping("/update")
    public Result<String> update(@RequestBody Notice notice) {
        if (notice.getId() == null) {
            return Result.error("缺少公告 id");
        }
        boolean success = noticeService.updateById(notice);
        return success ? Result.success("修改成功") : Result.error("修改失败");
    }

    /**
     * 置顶 / 取消置顶
     */
    @PutMapping("/important/{id}")
    public Result<String> toggleImportant(@PathVariable Long id, @RequestParam Integer important) {
        Notice notice = noticeService.getById(id);
        if (notice == null) {
            return Result.error("公告不存在");
        }
        notice.setImportant(important != null && important == 1 ? 1 : 0);
        noticeService.updateById(notice);
        return Result.success(notice.getImportant() == 1 ? "已置顶" : "已取消置顶");
    }

    /**
     * 删除公告（逻辑删除，数据保留在库里）
     */
    @DeleteMapping("/delete/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = noticeService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }
}
