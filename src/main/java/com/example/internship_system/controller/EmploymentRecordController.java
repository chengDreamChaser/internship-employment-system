package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.EmploymentRecord;
import com.example.internship_system.service.EmploymentRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@CrossOrigin // 解决跨域问题
@RestController
@RequestMapping("/employment")
public class EmploymentRecordController {

    @Autowired
    private EmploymentRecordService employmentService;

    @PostMapping("/submit")
    public Result<String> submit(@RequestBody EmploymentRecord record) {
        record.setStatus(0);
        record.setCreateTime(LocalDateTime.now());
        boolean success = employmentService.save(record);
        return success ? Result.success("就业登记提交成功") : Result.error("提交失败");
    }

    @PutMapping("/audit/{id}")
    public Result<String> audit(@PathVariable Long id, @RequestParam Integer status) {
        EmploymentRecord record = employmentService.getById(id);
        if (record == null) return Result.error("记录不存在");

        record.setStatus(status);
        boolean success = employmentService.updateById(record);
        return success ? Result.success("审核完成") : Result.error("审核失败");
    }

    @GetMapping("/page")
    public Result<Page<EmploymentRecord>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String studentNo) {

        Page<EmploymentRecord> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<EmploymentRecord> wrapper = new LambdaQueryWrapper<>();

        if (studentNo != null && !studentNo.isEmpty()) {
            wrapper.eq(EmploymentRecord::getStudentNo, studentNo);
        }
        wrapper.orderByDesc(EmploymentRecord::getCreateTime);

        return Result.success(employmentService.page(page, wrapper));
    }
}