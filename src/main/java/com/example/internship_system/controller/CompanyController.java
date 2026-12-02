package com.example.internship_system.controller;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.CityUtils;
import com.example.internship_system.common.OperatorLog;
import com.example.internship_system.common.PhoneUtils;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Company;
import com.example.internship_system.entity.EmploymentRecord;
import com.example.internship_system.entity.InternshipRecord;
import com.example.internship_system.service.CompanyService;
import com.example.internship_system.service.EmploymentRecordService;
import com.example.internship_system.service.InternshipRecordService;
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
import java.time.LocalDateTime;
import java.util.*;

/**
 * 企业库管理
 * - 分页 / 列表 / 增删改
 * - 批量导入 / 模板下载 / 导出名录
 * - 删除保护：被实习或就业记录引用时不允许删除
 */
@CrossOrigin
@RestController
@RequestMapping("/company")
public class CompanyController {

    @Autowired
    private CompanyService companyService;

    @Autowired
    private InternshipRecordService internshipService;

    @Autowired
    private EmploymentRecordService employmentService;

    // ==================== 查询 ====================

    @GetMapping("/page")
    public Result<Page<Company>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String companyName,
            @RequestParam(required = false) String city) {

        Page<Company> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Company> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(companyName)) {
            wrapper.like(Company::getCompanyName, companyName);
        }
        if (StringUtils.hasText(city)) {
            wrapper.eq(Company::getCity, CityUtils.normalize(city));
        }
        wrapper.orderByDesc(Company::getId);
        return Result.success(companyService.page(page, wrapper));
    }

    /**
     * 下拉列表（学生提交时选择企业）
     */
    @GetMapping("/list")
    public Result<List<Company>> list() {
        return Result.success(companyService.list(new LambdaQueryWrapper<Company>()
                .orderByAsc(Company::getCompanyName)));
    }

    // ==================== 增删改 ====================

    @PostMapping("/add")
    @OperatorLog(module = "企业库", action = "新增企业")
    public Result<String> add(@RequestBody Company company) {
        if (!StringUtils.hasText(company.getCompanyName())) {
            return Result.error("企业名称不能为空");
        }
        String name = company.getCompanyName().trim();
        long same = companyService.count(new LambdaQueryWrapper<Company>()
                .eq(Company::getCompanyName, name));
        if (same > 0) {
            return Result.error("企业「" + name + "」已存在");
        }
        // 电话校验（可留空）
        if (!PhoneUtils.isBlank(company.getPhone())) {
            if (!PhoneUtils.isValid(company.getPhone())) {
                return Result.error("联系电话格式不正确");
            }
            company.setPhone(PhoneUtils.clean(company.getPhone()));
        } else {
            company.setPhone(null);
        }
        company.setCompanyName(name);
        company.setCity(CityUtils.fromCascader(company.getCity()));
        company.setCreateTime(LocalDateTime.now());
        boolean success = companyService.save(company);
        return success ? Result.success("添加成功") : Result.error("添加失败");
    }

    @PutMapping("/update")
    @OperatorLog(module = "企业库", action = "修改企业")
    public Result<String> update(@RequestBody Company company) {
        if (company.getId() == null) return Result.error("缺少企业 id");
        // 改名时检查重名
        if (StringUtils.hasText(company.getCompanyName())) {
            String name = company.getCompanyName().trim();
            long same = companyService.count(new LambdaQueryWrapper<Company>()
                    .eq(Company::getCompanyName, name)
                    .ne(Company::getId, company.getId()));
            if (same > 0) {
                return Result.error("企业「" + name + "」已存在");
            }
            company.setCompanyName(name);
        }
        if (!PhoneUtils.isBlank(company.getPhone())) {
            if (!PhoneUtils.isValid(company.getPhone())) {
                return Result.error("联系电话格式不正确");
            }
            company.setPhone(PhoneUtils.clean(company.getPhone()));
        }
        company.setCity(CityUtils.fromCascader(company.getCity()));
        boolean success = companyService.updateById(company);
        return success ? Result.success("修改成功") : Result.error("修改失败");
    }

    @DeleteMapping("/delete/{id}")
    @OperatorLog(module = "企业库", action = "删除企业")
    public Result<String> delete(@PathVariable Long id) {
        Company company = companyService.getById(id);
        if (company == null) return Result.error("企业不存在");

        long usedByIntern = internshipService.count(new LambdaQueryWrapper<InternshipRecord>()
                .eq(InternshipRecord::getCompanyName, company.getCompanyName()));
        long usedByEmploy = employmentService.count(new LambdaQueryWrapper<EmploymentRecord>()
                .eq(EmploymentRecord::getCompanyName, company.getCompanyName()));
        if (usedByIntern + usedByEmploy > 0) {
            return Result.error("该企业已被 " + (usedByIntern + usedByEmploy) + " 条实习/就业记录引用，不能删除");
        }
        boolean success = companyService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    // ==================== 导出 / 模板 / 导入 ====================

    /**
     * 导出企业名录
     */
    @GetMapping("/export")
    public void export(HttpServletResponse response) throws IOException {
        String fileName = URLEncoder.encode("企业名录", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        List<CompanyRow> rows = new ArrayList<>();
        for (Company c : companyService.list(new LambdaQueryWrapper<Company>().orderByAsc(Company::getId))) {
            CompanyRow row = new CompanyRow();
            row.setCompanyName(c.getCompanyName());
            row.setContactPerson(c.getContactPerson());
            row.setPhone(c.getPhone());
            row.setCity(c.getCity());
            row.setCreateTime(c.getCreateTime() == null ? null
                    : c.getCreateTime().toString().replace('T', ' ').substring(0, 19));
            rows.add(row);
        }
        EasyExcel.write(response.getOutputStream(), CompanyRow.class)
                .sheet("企业名录")
                .doWrite(rows);
    }

    /**
     * 下载企业导入模板
     */
    @GetMapping("/template")
    public void template(HttpServletResponse response) throws IOException {
        String fileName = URLEncoder.encode("企业批量导入模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        List<List<String>> head = new ArrayList<>();
        head.add(Collections.singletonList("企业名称"));
        head.add(Collections.singletonList("联系人"));
        head.add(Collections.singletonList("联系电话"));
        head.add(Collections.singletonList("所在城市"));

        List<List<Object>> demo = new ArrayList<>();
        demo.add(Arrays.asList("武汉某某科技有限公司", "张三", "13800138000", "武汉"));
        demo.add(Arrays.asList("深圳某某网络有限公司", "李四", "0755-12345678", "深圳"));

        EasyExcel.write(response.getOutputStream())
                .head(head)
                .sheet("导入模板")
                .doWrite(demo);
    }

    /**
     * 批量导入企业：按企业名称去重，重复的跳过
     */
    @PostMapping("/import")
    @OperatorLog(module = "企业库", action = "批量导入企业")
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

        // 预加载已有企业名，减少查询
        Set<String> exists = new HashSet<>();
        for (Company c : companyService.list()) {
            exists.add(c.getCompanyName());
        }

        int success = 0, skip = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            Map<Integer, String> row = rows.get(i);
            String name = trim(row.get(0));
            String contact = trim(row.get(1));
            String phone = trim(row.get(2));
            String city = trim(row.get(3));
            int lineNo = i + 2;

            if (!StringUtils.hasText(name)) {
                // 整行为空则直接跳过，不报错
                if (!StringUtils.hasText(contact) && !StringUtils.hasText(phone) && !StringUtils.hasText(city)) {
                    continue;
                }
                errors.add("第 " + lineNo + " 行：企业名称为空，已跳过");
                skip++;
                continue;
            }

            if (exists.contains(name)) {
                errors.add("第 " + lineNo + " 行：企业「" + name + "」已存在，已跳过");
                skip++;
                continue;
            }

            // 电话：不合法就置空，不影响整行导入
            String cleanPhone = null;
            if (StringUtils.hasText(phone)) {
                if (PhoneUtils.isValid(phone)) {
                    cleanPhone = PhoneUtils.clean(phone);
                } else {
                    errors.add("第 " + lineNo + " 行：电话「" + phone + "」格式不正确，已置空");
                }
            }

            Company c = new Company();
            c.setCompanyName(name);
            c.setContactPerson(contact);
            c.setPhone(cleanPhone);
            c.setCity(CityUtils.normalize(city));
            c.setCreateTime(LocalDateTime.now());

            if (companyService.save(c)) {
                exists.add(name);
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

    private static String trim(String v) {
        return v == null ? null : v.trim();
    }

    @Data
    @ExcelIgnoreUnannotated
    public static class CompanyRow {
        @ExcelProperty(value = "企业名称", index = 0)
        private String companyName;
        @ExcelProperty(value = "联系人", index = 1)
        private String contactPerson;
        @ExcelProperty(value = "联系电话", index = 2)
        private String phone;
        @ExcelProperty(value = "所在城市", index = 3)
        private String city;
        @ExcelProperty(value = "录入时间", index = 4)
        private String createTime;
    }
}
