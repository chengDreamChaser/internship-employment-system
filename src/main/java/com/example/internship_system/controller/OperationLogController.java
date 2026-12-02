package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.LoginContext;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.OperationLog;
import com.example.internship_system.mapper.OperationLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 操作日志查询（管理员）
 */
@CrossOrigin
@RestController
@RequestMapping("/log")
public class OperationLogController {

    @Autowired
    private OperationLogMapper operationLogMapper;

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
            wrapper.like(OperationLog::getOperatorName, operator);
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
}
