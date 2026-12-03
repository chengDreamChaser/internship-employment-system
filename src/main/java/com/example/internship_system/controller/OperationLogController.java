package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.LoginContext;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.OperationLog;
import com.example.internship_system.entity.Teacher;
import com.example.internship_system.mapper.TeacherMapper;
import com.example.internship_system.mapper.OperationLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志查询（管理员）
 */
@CrossOrigin
@RestController
@RequestMapping("/log")
public class OperationLogController {

    @Autowired
    private OperationLogMapper operationLogMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @GetMapping("/page")
    public Result<Page<OperationLog>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "15") Integer pageSize,
            @RequestParam(required = false) String operator,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String keyword) {

        if (!LoginContext.getOrDefault().isAdmin()) {
            return Result.error("只有管理员可以查看操作日志");
        }
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(operator)) {
            // 同时匹配姓名和账号（学生账号即学号），支持模糊搜索
            wrapper.and(w -> w.like(OperationLog::getOperatorName, operator)
                    .or().like(OperationLog::getOperator, operator));
        }
        if (StringUtils.hasText(module)) {
            wrapper.eq(OperationLog::getModule, module);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(OperationLog::getAction, keyword)
                    .or().like(OperationLog::getDetail, keyword));
        }
        wrapper.orderByDesc(OperationLog::getCreateTime);
        return Result.success(operationLogMapper.selectPage(new Page<>(pageNum, pageSize), wrapper));
    }

    @GetMapping("/modules")
    public Result<java.util.List<String>> modules() {
        return Result.success(operationLogMapper.selectList(new LambdaQueryWrapper<OperationLog>()
                        .select(OperationLog::getModule).groupBy(OperationLog::getModule))
                .stream().map(OperationLog::getModule).filter(m -> m != null && !m.isBlank()).toList());
    }

    // ==================== 删除（仅超级管理员） ====================

    /**
     * 删除单条日志。
     * 只有超级管理员（role=admin）可以执行。
     */
    @DeleteMapping("/delete/{id}")
    @com.example.internship_system.common.OperatorLog(module = "操作日志", action = "删除日志")
    public Result<String> delete(@PathVariable Long id) {
        if (!isSuperAdmin()) {
            return Result.error("只有超级管理员可以删除操作日志");
        }
        OperationLog log = operationLogMapper.selectById(id);
        if (log == null) {
            return Result.error("日志不存在或已被删除");
        }
        int rows = operationLogMapper.deleteById(id);
        return rows > 0 ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 批量删除日志。
     */
    @DeleteMapping("/deleteBatch")
    @com.example.internship_system.common.OperatorLog(module = "操作日志", action = "批量删除日志")
    public Result<String> deleteBatch(@RequestBody List<Long> ids) {
        if (!isSuperAdmin()) {
            return Result.error("只有超级管理员可以删除操作日志");
        }
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的日志");
        }
        int rows = operationLogMapper.deleteBatchIds(ids);
        return Result.success("已删除 " + rows + " 条日志");
    }

    /**
     * 清空日志（支持按时间范围）。
     *
     * @param beforeDays 只删除 N 天前的日志；不传则全部清空
     */
    @DeleteMapping("/clear")
    @com.example.internship_system.common.OperatorLog(module = "操作日志", action = "清空日志")
    public Result<String> clear(@RequestParam(required = false) Integer beforeDays) {
        if (!isSuperAdmin()) {
            return Result.error("只有超级管理员可以清空操作日志");
        }
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (beforeDays != null && beforeDays > 0) {
            wrapper.lt(OperationLog::getCreateTime, LocalDateTime.now().minusDays(beforeDays));
        }
        int rows = operationLogMapper.delete(wrapper);
        return Result.success(beforeDays != null && beforeDays > 0
                ? "已清理 " + beforeDays + " 天前的 " + rows + " 条日志"
                : "已清空全部 " + rows + " 条日志");
    }

    /**
     * 判定当前用户是否为超级管理员。
     * <p>
     * teacher 表里 role_level = 0 表示超级管理员，1 表示普通教师。
     * 这里同时允许 role=admin 的账号，保证内置管理员账号可用。
     */
    private boolean isSuperAdmin() {
        LoginContext.CurrentUser user = LoginContext.get();
        if (user == null) {
            return false;
        }
        if (user.isAdmin()) {
            return true;
        }
        if (user.isTeacher() && StringUtils.hasText(user.getNo())) {
            Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                    .eq(Teacher::getUsername, user.getNo()).last("LIMIT 1"));
            return teacher != null && teacher.getRoleLevel() != null && teacher.getRoleLevel() == 0;
        }
        return false;
    }
}
