package com.example.internship_system.controller;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.LoginContext;
import com.example.internship_system.common.OperatorLog;
import com.example.internship_system.common.Result;
import com.example.internship_system.common.StatusConstants;
import com.example.internship_system.entity.InternshipRecord;
import com.example.internship_system.mapper.InternshipRecordMapper;
import com.example.internship_system.service.InternshipRecordService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin
@RestController
@RequestMapping("/internship")
public class InternshipRecordController {

    @Autowired
    private InternshipRecordService internshipService;

    @Autowired
    private InternshipRecordMapper internshipMapper;

    // 1. 提交实习申请
    @PostMapping("/submit")
    @OperatorLog(module = "实习管理", action = "提交实习申请")
    public Result<String> submit(@RequestBody InternshipRecord record) {
        if (!StringUtils.hasText(record.getStudentNo()) || !StringUtils.hasText(record.getCompanyName())) {
            return Result.error("学号和实习企业不能为空");
        }
        // 同一学生只允许一条待审核申请
        long pending = internshipService.count(new LambdaQueryWrapper<InternshipRecord>()
                .eq(InternshipRecord::getStudentNo, record.getStudentNo())
                .eq(InternshipRecord::getStatus, StatusConstants.PENDING));
        if (pending > 0) {
            return Result.error("你已有一条待审核的实习申请，请先等待审核或撤回");
        }
        if (record.getStartDate() != null && record.getEndDate() != null
                && record.getEndDate().isBefore(record.getStartDate())) {
            return Result.error("结束日期不能早于开始日期");
        }
        // 工作城市必填（前端已强制，这里兜底防止绕过）
        if (!StringUtils.hasText(record.getCity())) {
            return Result.error("请选择工作城市");
        }
        record.setCity(com.example.internship_system.common.CityUtils.fromCascader(record.getCity()));
        if (!StringUtils.hasText(record.getCity())) {
            return Result.error("工作城市格式不正确，请重新选择");
        }
        record.setStatus(StatusConstants.PENDING);
        record.setAuditor(null);
        record.setAuditTime(null);
        record.setCreateTime(LocalDateTime.now());
        boolean success = internshipService.save(record);
        return success ? Result.success("提交成功，等待审核") : Result.error("提交失败");
    }

    // 2. 老师单条审核（记录审核人和审核时间）
    @PutMapping("/audit/{id}")
    @OperatorLog(module = "实习管理", action = "审核实习")
    public Result<String> audit(
            @PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) String rejectReason) {

        InternshipRecord record = internshipService.getById(id);
        if (record == null) return Result.error("记录不存在");
        if (record.getStatus() != null && record.getStatus() != StatusConstants.PENDING) {
            return Result.error("该记录已审核，请勿重复操作！");
        }

        record.setStatus(status);
        LoginContext.CurrentUser user = LoginContext.getOrDefault();
        record.setAuditor(user.getName());
        record.setAuditTime(LocalDateTime.now());
        if (status == StatusConstants.REJECTED) {
            if (!StringUtils.hasText(rejectReason)) return Result.error("驳回必须填写原因");
            record.setRejectReason(rejectReason);
        } else {
            record.setRejectReason(null);
        }

        boolean success = internshipService.updateById(record);
        return success ? Result.success("审核完成") : Result.error("审核失败");
    }

    // 3. 学生撤回申请
    @DeleteMapping("/withdraw/{id}")
    @OperatorLog(module = "实习管理", action = "撤回实习申请")
    public Result<String> withdraw(@PathVariable Long id) {
        InternshipRecord record = internshipService.getById(id);
        if (record == null) return Result.error("记录不存在");
        if (record.getStatus() == null || record.getStatus() != StatusConstants.PENDING) {
            return Result.error("只能撤回待审核的记录");
        }
        boolean success = internshipService.removeById(id);
        return success ? Result.success("撤回成功") : Result.error("撤回失败");
    }

    // 4. 老师一键批量审核通过
    @PutMapping("/batchAudit")
    @OperatorLog(module = "实习管理", action = "批量审核实习")
    public Result<String> batchAudit(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) return Result.error("请选择要审核的记录");
        LoginContext.CurrentUser user = LoginContext.getOrDefault();
        int count = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Long id : ids) {
            InternshipRecord record = internshipService.getById(id);
            if (record != null && record.getStatus() != null && record.getStatus() == StatusConstants.PENDING) {
                record.setStatus(StatusConstants.APPROVED);
                record.setAuditor(user.getName());
                record.setAuditTime(now);
                record.setRejectReason(null);
                internshipService.updateById(record);
                count++;
            }
        }
        return Result.success("成功批量审核 " + count + " 条记录");
    }

    // 5. 分页查询（联表，带出姓名和电话）
    @GetMapping("/page")
    public Result<Page<InternshipRecord>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {

        Page<InternshipRecord> page = new Page<>(pageNum, pageSize);
        // keyword 支持按姓名或学号模糊搜索
        IPage<InternshipRecord> result = internshipMapper.selectRecordWithName(page, keyword, studentNo, status);
        return Result.success((Page<InternshipRecord>) result);
    }

    // 6. 单条详情
    @GetMapping("/detail/{id}")
    public Result<InternshipRecord> detail(@PathVariable Long id) {
        InternshipRecord record = internshipService.getById(id);
        if (record == null) return Result.error("记录不存在");
        return Result.success(record);
    }

    // 7. 学生提交实习总结与附件
    @PutMapping("/summary/{id}")
    @OperatorLog(module = "实习管理", action = "提交实习总结")
    public Result<String> submitSummary(@PathVariable Long id, @RequestBody Map<String, String> body) {
        InternshipRecord record = internshipService.getById(id);
        if (record == null) return Result.error("记录不存在");
        if (record.getStatus() == null || record.getStatus() != StatusConstants.APPROVED) {
            return Result.error("只有审核通过后的实习才能提交总结");
        }
        String summary = body.get("summary");
        if (!StringUtils.hasText(summary)) {
            return Result.error("实习总结内容不能为空");
        }
        if (summary.length() < 50) {
            return Result.error("实习总结至少 50 字，请认真填写");
        }
        record.setSummary(summary);
        record.setAttachment(body.get("attachment"));
        record.setSummaryTime(LocalDateTime.now());
        internshipService.updateById(record);
        return Result.success("实习总结提交成功");
    }

    // 8. 教师评分
    @PutMapping("/score/{id}")
    @OperatorLog(module = "实习管理", action = "实习评分")
    public Result<String> score(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        if (!LoginContext.getOrDefault().isTeacher()) {
            return Result.error("只有教师可以评分");
        }
        InternshipRecord record = internshipService.getById(id);
        if (record == null) return Result.error("记录不存在");
        if (record.getSummary() == null) {
            return Result.error("学生尚未提交实习总结，无法评分");
        }
        Object scoreObj = body.get("score");
        if (scoreObj == null) return Result.error("请填写成绩");
        double score = Double.parseDouble(String.valueOf(scoreObj));
        if (score < 0 || score > 100) return Result.error("成绩范围为 0-100");

        String level;
        if (score >= 90) level = "优";
        else if (score >= 80) level = "良";
        else if (score >= 70) level = "中";
        else if (score >= 60) level = "及格";
        else level = "不及格";

        record.setScore(java.math.BigDecimal.valueOf(score));
        record.setScoreLevel(level);
        record.setScoreComment(String.valueOf(body.getOrDefault("comment", "")));
        record.setScoreTime(LocalDateTime.now());
        record.setScorer(LoginContext.getOrDefault().getName());
        internshipService.updateById(record);
        return Result.success("评分完成：" + score + " 分（" + level + "）");
    }

    // 9. 审核时间线
    @GetMapping("/timeline/{id}")
    public Result<List<Map<String, Object>>> timeline(@PathVariable Long id) {
        InternshipRecord record = internshipService.getById(id);
        if (record == null) return Result.error("记录不存在");

        List<Map<String, Object>> steps = new ArrayList<>();
        steps.add(step("提交申请", record.getCreateTime(), "学生提交实习申请", "primary"));
        if (record.getStatus() != null && record.getStatus() == StatusConstants.PENDING) {
            steps.add(step("等待审核", null, "等待教师审核", "warning"));
        }
        if (record.getAuditTime() != null) {
            boolean pass = record.getStatus() != null && record.getStatus() == StatusConstants.APPROVED;
            steps.add(step(pass ? "审核通过" : "审核驳回", record.getAuditTime(),
                    (record.getAuditor() == null ? "" : "审核人：" + record.getAuditor())
                            + (pass ? "" : "　原因：" + (record.getRejectReason() == null ? "" : record.getRejectReason())),
                    pass ? "success" : "danger"));
        }
        if (record.getSummaryTime() != null) {
            steps.add(step("提交实习总结", record.getSummaryTime(), "学生已提交实习总结", "primary"));
        }
        if (record.getScoreTime() != null) {
            steps.add(step("教师评分", record.getScoreTime(),
                    "评分教师：" + record.getScorer() + "　成绩：" + record.getScore() + "（" + record.getScoreLevel() + "）",
                    "success"));
        }
        return Result.success(steps);
    }

    private Map<String, Object> step(String title, LocalDateTime time, String desc, String type) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("title", title);
        m.put("time", time);
        m.put("desc", desc);
        m.put("type", type);
        return m;
    }

    // 10. 实习到期提醒：已通过且结束日期在 N 天内
    @GetMapping("/expiring")
    public Result<List<com.example.internship_system.dto.ExpiringInternship>> expiring(
            @RequestParam(defaultValue = "7") Integer days) {
        int d = Math.min(Math.max(days, 1), 60);
        LocalDate today = LocalDate.now();
        LocalDate deadline = today.plusDays(d);

        List<InternshipRecord> list = internshipMapper.selectRecordWithName(
                new Page<>(1, 500), null, StatusConstants.APPROVED).getRecords();

        List<com.example.internship_system.dto.ExpiringInternship> result = new ArrayList<>();
        for (InternshipRecord r : list) {
            if (r.getEndDate() == null) continue;
            if (r.getEndDate().isBefore(today) || r.getEndDate().isAfter(deadline)) continue;
            com.example.internship_system.dto.ExpiringInternship item =
                    new com.example.internship_system.dto.ExpiringInternship();
            item.setId(r.getId());
            item.setStudentNo(r.getStudentNo());
            item.setName(r.getName());
            item.setPhone(r.getPhone());
            item.setCompanyName(r.getCompanyName());
            item.setPosition(r.getPosition());
            item.setStartDate(r.getStartDate());
            item.setEndDate(r.getEndDate());
            item.setDaysLeft(ChronoUnit.DAYS.between(today, r.getEndDate()));
            item.setSummarySubmitted(r.getSummary() != null && !r.getSummary().isBlank());
            result.add(item);
        }
        result.sort(java.util.Comparator.comparing(com.example.internship_system.dto.ExpiringInternship::getDaysLeft));
        return Result.success(result);
    }

    // 11. 导出 Excel 报表
    @GetMapping("/export")
    public void exportExcel(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("实习记录报表", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        List<InternshipRecord> list = internshipMapper
                .selectRecordWithName(new Page<>(1, 50000), null, null).getRecords();
        EasyExcel.write(response.getOutputStream(), InternshipRecord.class)
                .sheet("实习数据")
                .doWrite(list);
    }
}
