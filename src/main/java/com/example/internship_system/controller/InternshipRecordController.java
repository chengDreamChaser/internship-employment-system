package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.InternshipRecord;
import com.example.internship_system.service.InternshipRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@CrossOrigin
@RestController
@RequestMapping("/internship")
public class InternshipRecordController {

    @Autowired
    private InternshipRecordService internshipService;

    @PostMapping("/submit")
    public Result<String> submit(@RequestBody InternshipRecord record) {
        record.setStatus(0);
        record.setCreateTime(LocalDateTime.now());
        boolean success = internshipService.save(record);
        return success ? Result.success("提交成功，等待审核") : Result.error("提交失败");
    }

    @PutMapping("/audit/{id}")
    public Result<String> audit(
            @PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) String rejectReason) {

        InternshipRecord record = internshipService.getById(id);
        if (record == null) {
            return Result.error("记录不存在");
        }

        // 核心拦截：如果状态不是 0（待审核），说明已经审核过了
        if (record.getStatus() != 0) {
            return Result.error("该记录已审核，请勿重复操作！");
        }

        record.setStatus(status);

        if (status == 2) {
            if (rejectReason == null || rejectReason.trim().isEmpty()) {
                return Result.error("驳回必须填写原因");
            }
            record.setRejectReason(rejectReason);
        } else if (status == 1) {
            record.setRejectReason(null); // 通过则清空原因
        }

        boolean success = internshipService.updateById(record);
        return success ? Result.success("审核完成") : Result.error("审核失败");
    }

    @GetMapping("/page")
    public Result<Page<InternshipRecord>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) Integer status) {

        Page<InternshipRecord> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<InternshipRecord> wrapper = new LambdaQueryWrapper<>();

        if (studentNo != null && !studentNo.isEmpty()) {
            wrapper.eq(InternshipRecord::getStudentNo, studentNo);
        }
        if (status != null) {
            wrapper.eq(InternshipRecord::getStatus, status);
        }
        wrapper.orderByDesc(InternshipRecord::getCreateTime);

        return Result.success(internshipService.page(page, wrapper));
    }
}