package com.example.internship_system.controller;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.Result;
import com.example.internship_system.common.StatusConstants;
import com.example.internship_system.entity.EmploymentRecord;
import com.example.internship_system.entity.InternshipRecord;
import com.example.internship_system.entity.Student;
import com.example.internship_system.mapper.EmploymentRecordMapper;
import com.example.internship_system.mapper.InternshipRecordMapper;
import com.example.internship_system.service.EmploymentRecordService;
import com.example.internship_system.service.StudentService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 就业管理
 * - 学生：提交、撤回、查看自己的记录
 * - 老师：分页查询（联表）、审核、驳回、批量审核、导出 Excel、模板下载、Excel 导入
 */
@CrossOrigin
@RestController
@RequestMapping("/employment")
public class EmploymentRecordController {

    @Autowired
    private EmploymentRecordService employmentService;

    @Autowired
    private EmploymentRecordMapper employmentMapper;

    @Autowired
    private InternshipRecordMapper internshipMapper;

    @Autowired
    private StudentService studentService;

    // ==================== 学生端 ====================

    @PostMapping("/submit")
    public Result<String> submit(@RequestBody EmploymentRecord record) {
        if (!StringUtils.hasText(record.getStudentNo()) || !StringUtils.hasText(record.getCompanyName())
                || !StringUtils.hasText(record.getPosition())) {
            return Result.error("学号、就业企业、就业岗位不能为空");
        }
        // 同一学生已有“待审核”的就业登记时，不允许重复提交
        long pending = employmentService.count(new LambdaQueryWrapper<EmploymentRecord>()
                .eq(EmploymentRecord::getStudentNo, record.getStudentNo())
                .eq(EmploymentRecord::getStatus, StatusConstants.PENDING));
        if (pending > 0) {
            return Result.error("你已有一条待审核的就业登记，请先等待审核或撤回");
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
        record.setCreateTime(LocalDateTime.now());
        boolean success = employmentService.save(record);
        return success ? Result.success("就业登记提交成功") : Result.error("提交失败");
    }

    @DeleteMapping("/withdraw/{id}")
    public Result<String> withdraw(@PathVariable Long id) {
        EmploymentRecord record = employmentService.getById(id);
        if (record == null) return Result.error("记录不存在");
        if (record.getStatus() == null || record.getStatus() != StatusConstants.PENDING) {
            return Result.error("只能撤回待审核的记录");
        }
        boolean success = employmentService.removeById(id);
        return success ? Result.success("撤回成功") : Result.error("撤回失败");
    }

    // ==================== 老师端 ====================

    /**
     * 联表分页查询（学号 / 企业 / 状态 三个条件）
     */
    @GetMapping("/page")
    public Result<Page<EmploymentRecord>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String companyName,
            @RequestParam(required = false) Integer status) {

        Page<EmploymentRecord> page = new Page<>(pageNum, pageSize);
        // keyword 支持按姓名或学号模糊搜索
        IPage<EmploymentRecord> result = employmentMapper.selectRecordWithStudent(page, keyword, studentNo, companyName, status);
        return Result.success((Page<EmploymentRecord>) result);
    }

    @PutMapping("/audit/{id}")
    public Result<String> audit(@PathVariable Long id,
                                @RequestParam Integer status,
                                @RequestParam(required = false) String rejectReason) {
        EmploymentRecord record = employmentService.getById(id);
        if (record == null) return Result.error("记录不存在");
        if (record.getStatus() != null && record.getStatus() != StatusConstants.PENDING) {
            return Result.error("该记录已审核，请勿重复操作！");
        }
        if (status == StatusConstants.REJECTED && !StringUtils.hasText(rejectReason)) {
            return Result.error("驳回必须填写原因");
        }
        record.setStatus(status);
        record.setRejectReason(status == StatusConstants.REJECTED ? rejectReason : null);
        boolean success = employmentService.updateById(record);
        return success ? Result.success("审核完成") : Result.error("审核失败");
    }

    @PutMapping("/batchAudit")
    public Result<String> batchAudit(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) return Result.error("请选择要审核的记录");
        int count = 0;
        for (Long id : ids) {
            EmploymentRecord record = employmentService.getById(id);
            if (record != null && record.getStatus() != null && record.getStatus() == StatusConstants.PENDING) {
                record.setStatus(StatusConstants.APPROVED);
                employmentService.updateById(record);
                count++;
            }
        }
        return Result.success("成功批量审核通过 " + count + " 条记录");
    }

    /**
     * 导出就业报表（含学号、姓名、电话）
     */
    @GetMapping("/export")
    public void exportExcel(HttpServletResponse response) throws IOException {
        String fileName = URLEncoder.encode("就业记录报表", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        List<EmploymentRecord> list = employmentMapper
                .selectRecordWithStudent(new Page<>(1, 50000), null, null, null).getRecords();

        EasyExcel.write(response.getOutputStream(), EmploymentExportRow.class)
                .sheet("就业数据")
                .doWrite(toExportRows(list));
    }

    /**
     * 下载导入模板
     */
    @GetMapping("/template")
    public void template(HttpServletResponse response) throws IOException {
        String fileName = URLEncoder.encode("就业登记导入模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        List<List<String>> head = new ArrayList<>();
        head.add(Collections.singletonList("学号"));
        head.add(Collections.singletonList("就业企业"));
        head.add(Collections.singletonList("就业岗位"));
        head.add(Collections.singletonList("薪资"));
        head.add(Collections.singletonList("签约日期"));

        List<List<Object>> demoRow = new ArrayList<>();
        demoRow.add(Arrays.asList("2025311008", "某某科技有限公司", "Java开发工程师", "10k-15k", "2026-09-01"));

        EasyExcel.write(response.getOutputStream())
                .head(head)
                .sheet("导入模板")
                .doWrite(demoRow);
    }

    /**
     * 导入就业记录：按学号匹配学生；同学生 + 同企业 + 同岗位 视为重复，跳过
     */
    @PostMapping("/import")
    public Result<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) return Result.error("请选择 Excel 文件");

        List<Map<Integer, String>> rows = new ArrayList<>();
        try (InputStream in = file.getInputStream()) {
            EasyExcel.read(in, new ReadListener<Map<Integer, String>>() {
                @Override
                public void invoke(Map<Integer, String> data, AnalysisContext context) {
                    rows.add(data);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().headRowNumber(1).doRead();
        } catch (Exception e) {
            return Result.error("文件解析失败：" + e.getMessage());
        }
        if (rows.isEmpty()) return Result.error("Excel 中没有数据行");

        int success = 0, skip = 0;
        List<String> errors = new ArrayList<>();
        Map<String, Boolean> studentExists = new HashMap<>();

        for (int i = 0; i < rows.size(); i++) {
            Map<Integer, String> row = rows.get(i);
            String studentNo = trim(toStr(row.get(0)));
            String companyName = trim(toStr(row.get(1)));
            String position = trim(toStr(row.get(2)));
            String salary = trim(toStr(row.get(3)));
            String signDate = trim(toStr(row.get(4)));
            int lineNo = i + 2; // 表头占第 1 行

            if (!StringUtils.hasText(studentNo) && !StringUtils.hasText(companyName)) {
                continue;
            }
            if (!StringUtils.hasText(studentNo) || !StringUtils.hasText(companyName)) {
                errors.add("第 " + lineNo + " 行：学号或就业企业为空，已跳过");
                skip++;
                continue;
            }
            if (!studentExists.containsKey(studentNo)) {
                Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                        .eq(Student::getStudentNo, studentNo));
                studentExists.put(studentNo, student != null);
            }
            if (!studentExists.get(studentNo)) {
                errors.add("第 " + lineNo + " 行：学号 " + studentNo + " 不存在，已跳过");
                skip++;
                continue;
            }

            String safePosition = position == null ? "" : position;
            long dup = employmentService.count(new LambdaQueryWrapper<EmploymentRecord>()
                    .eq(EmploymentRecord::getStudentNo, studentNo)
                    .eq(EmploymentRecord::getCompanyName, companyName)
                    .eq(EmploymentRecord::getPosition, safePosition));
            if (dup > 0) {
                errors.add("第 " + lineNo + " 行：重复记录（" + studentNo + " - " + companyName + "），已跳过");
                skip++;
                continue;
            }

            EmploymentRecord record = new EmploymentRecord();
            record.setStudentNo(studentNo);
            record.setCompanyName(companyName);
            record.setPosition(safePosition);
            record.setSalary(salary);
            record.setSignDate(parseDate(signDate));
            record.setStatus(StatusConstants.PENDING);
            record.setCreateTime(LocalDateTime.now());
            if (employmentService.save(record)) {
                success++;
            } else {
                skip++;
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("success", success);
        data.put("skip", skip);
        data.put("errors", errors);
        return Result.success(data);
    }

    /**
     * 学生端：我的实习 + 我的就业 概览（首页卡片用）
     */
    @GetMapping("/mySummary")
    public Result<Map<String, Object>> mySummary(@RequestParam String studentNo) {
        List<InternshipRecord> interns = internshipMapper
                .selectRecordWithName(new Page<>(1, 500), studentNo).getRecords();
        List<EmploymentRecord> employs = employmentMapper
                .selectRecordWithStudent(new Page<>(1, 500), studentNo, null, null).getRecords();

        long internPass = interns.stream().filter(r -> r.getStatus() != null && r.getStatus() == 1).count();
        long employPass = employs.stream().filter(r -> r.getStatus() != null && r.getStatus() == 1).count();
        long pending = interns.stream().filter(r -> r.getStatus() != null && r.getStatus() == 0).count()
                + employs.stream().filter(r -> r.getStatus() != null && r.getStatus() == 0).count();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("internCount", interns.size());
        data.put("internPass", internPass);
        data.put("employCount", employs.size());
        data.put("employPass", employPass);
        data.put("pending", pending);
        return Result.success(data);
    }

    // ==================== 工具方法 ====================

    private static String toStr(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private static String trim(String v) {
        return v == null ? null : v.trim();
    }

    private static LocalDate parseDate(String value) {
        if (!StringUtils.hasText(value)) return null;
        String v = value.replace('/', '-').replace('.', '-').trim();
        try {
            return LocalDate.parse(v);
        } catch (Exception e) {
            try {
                String[] p = v.split("-");
                if (p.length == 3) {
                    return LocalDate.of(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                }
            } catch (Exception ignored) {
            }
            return null;
        }
    }

    private static List<EmploymentExportRow> toExportRows(List<EmploymentRecord> list) {
        List<EmploymentExportRow> rows = new ArrayList<>();
        for (EmploymentRecord r : list) {
            EmploymentExportRow row = new EmploymentExportRow();
            row.setStudentNo(r.getStudentNo());
            row.setName(r.getName());
            row.setPhone(r.getPhone());
            row.setCompanyName(r.getCompanyName());
            row.setPosition(r.getPosition());
            row.setSalary(r.getSalary());
            row.setSignDate(r.getSignDate() == null ? null : r.getSignDate().toString());
            row.setStatus(StatusConstants.label(r.getStatus()));
            row.setCreateTime(r.getCreateTime() == null ? null
                    : r.getCreateTime().toString().replace('T', ' ').substring(0, 19));
            rows.add(row);
        }
        return rows;
    }

    /**
     * 导出用的行对象（全部用 String，避免 EasyExcel 日期转换问题）
     */
    @Data
    @ExcelIgnoreUnannotated
    public static class EmploymentExportRow {
        @ExcelProperty(value = "学号", index = 0)
        private String studentNo;
        @ExcelProperty(value = "学生姓名", index = 1)
        private String name;
        @ExcelProperty(value = "联系电话", index = 2)
        private String phone;
        @ExcelProperty(value = "就业企业", index = 3)
        private String companyName;
        @ExcelProperty(value = "就业岗位", index = 4)
        private String position;
        @ExcelProperty(value = "薪资", index = 5)
        private String salary;
        @ExcelProperty(value = "签约日期", index = 6)
        private String signDate;
        @ExcelProperty(value = "审核状态", index = 7)
        private String status;
        @ExcelProperty(value = "提交时间", index = 8)
        private String createTime;
    }
}
