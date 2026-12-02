package com.example.internship_system.controller;

import com.example.internship_system.common.ClassNameUtils;
import com.example.internship_system.common.PhoneUtils;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Student;
import com.example.internship_system.service.StudentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据清洗接口（管理员一次性执行）：
 * 1. 班级名称统一：一班 / 1班 / 计科一班 → 计科1班
 * 2. 手机号统一：去掉空格、横杠、括号；不合法的号码记录出来供人工核对，不自动删除
 */
@Slf4j
@CrossOrigin
@RestController
@RequestMapping("/maintenance")
public class DataMaintenanceController extends com.example.internship_system.common.DashboardSupport {

    @Autowired
    private StudentService studentService;

    @Autowired
    private com.example.internship_system.service.CompanyService companyService;

    /**
     * 预览：不修改数据，先看看会改哪些
     */
    @PostMapping("/normalize/preview")
    public Result<Map<String, Object>> preview() {
        return Result.success(buildPlan(false));
    }

    /**
     * 执行：真正写库
     */
    @PostMapping("/normalize/apply")
    public Result<Map<String, Object>> apply() {
        Map<String, Object> plan = buildPlan(true);
        return Result.success(plan);
    }

    /**
     * 企业数据清洗预览
     */
    @PostMapping("/company/preview")
    public Result<Map<String, Object>> companyPreview() {
        return Result.success(buildCompanyPlan(false));
    }

    /**
     * 企业数据清洗执行：电话去分隔符、城市规范化、无效电话标记出来
     */
    @PostMapping("/company/apply")
    public Result<Map<String, Object>> companyApply() {
        return Result.success(buildCompanyPlan(true));
    }

    private Map<String, Object> buildCompanyPlan(boolean apply) {
        List<com.example.internship_system.entity.Company> list = companyService.list();
        int phoneChanged = 0, cityChanged = 0, invalidPhone = 0;
        List<Map<String, String>> phoneChanges = new java.util.ArrayList<>();
        List<Map<String, String>> cityChanges = new java.util.ArrayList<>();
        List<Map<String, String>> invalidPhones = new java.util.ArrayList<>();

        for (com.example.internship_system.entity.Company c : list) {
            boolean needUpdate = false;

            // 电话：清洗分隔符；不合法记录到错误列表
            String rawPhone = c.getPhone();
            if (!com.example.internship_system.common.PhoneUtils.isBlank(rawPhone)) {
                String cleaned = com.example.internship_system.common.PhoneUtils.clean(rawPhone);
                if (!com.example.internship_system.common.PhoneUtils.isValid(rawPhone)) {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("companyName", c.getCompanyName());
                    item.put("phone", rawPhone);
                    invalidPhones.add(item);
                    invalidPhone++;
                } else if (!cleaned.equals(rawPhone)) {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("companyName", c.getCompanyName());
                    item.put("before", rawPhone);
                    item.put("after", cleaned);
                    phoneChanges.add(item);
                    if (apply) c.setPhone(cleaned);
                    needUpdate = true;
                    phoneChanged++;
                }
            }

            // 城市：规范化
            String newCity = com.example.internship_system.common.CityUtils.normalize(c.getCity());
            if (newCity != null && !newCity.equals(c.getCity())) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("companyName", c.getCompanyName());
                item.put("before", c.getCity());
                item.put("after", newCity);
                cityChanges.add(item);
                if (apply) c.setCity(newCity);
                needUpdate = true;
                cityChanged++;
            }

            if (apply && needUpdate) {
                com.example.internship_system.entity.Company patch = new com.example.internship_system.entity.Company();
                patch.setId(c.getId());
                patch.setPhone(c.getPhone());
                patch.setCity(c.getCity());
                companyService.updateById(patch);
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("applied", apply);
        data.put("totalCompanies", list.size());
        data.put("phoneChanged", phoneChanged);
        data.put("cityChanged", cityChanged);
        data.put("invalidPhone", invalidPhone);
        data.put("phoneChanges", phoneChanges);
        data.put("cityChanges", cityChanges);
        data.put("invalidPhones", invalidPhones);
        log.info("企业数据规范化{}：电话 {} 条，城市 {} 条，非法电话 {} 条",
                apply ? "执行完成" : "预览", phoneChanged, cityChanged, invalidPhone);
        return data;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> buildPlan(boolean apply) {
        List<Student> students = studentService.list();
        int classChanged = 0;
        int phoneChanged = 0;
        int phoneInvalid = 0;

        List<Map<String, String>> classChanges = new java.util.ArrayList<>();
        List<Map<String, String>> phoneChanges = new java.util.ArrayList<>();
        List<Map<String, String>> invalidPhones = new java.util.ArrayList<>();

        for (Student s : students) {
            boolean needUpdate = false;

            // 1. 班级名称
            String newClass = ClassNameUtils.normalize(s.getClassName());
            if (newClass != null && !newClass.equals(s.getClassName())) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("studentNo", s.getStudentNo());
                item.put("name", s.getName());
                item.put("before", s.getClassName());
                item.put("after", newClass);
                classChanges.add(item);
                if (apply) {
                    s.setClassName(newClass);
                }
                needUpdate = true;
                classChanged++;
            }

            // 2. 手机号
            String rawPhone = s.getPhone();
            if (!PhoneUtils.isBlank(rawPhone)) {
                String cleaned = PhoneUtils.clean(rawPhone);
                if (!PhoneUtils.isValid(rawPhone)) {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("studentNo", s.getStudentNo());
                    item.put("name", s.getName());
                    item.put("phone", rawPhone);
                    invalidPhones.add(item);
                    phoneInvalid++;
                } else if (!cleaned.equals(rawPhone)) {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("studentNo", s.getStudentNo());
                    item.put("name", s.getName());
                    item.put("before", rawPhone);
                    item.put("after", cleaned);
                    phoneChanges.add(item);
                    if (apply) {
                        s.setPhone(cleaned);
                    }
                    needUpdate = true;
                    phoneChanged++;
                }
            }

            if (apply && needUpdate) {
                // 只更新这两个字段，避免把密码等字段一起写回
                Student patch = new Student();
                patch.setId(s.getId());
                patch.setClassName(s.getClassName());
                patch.setPhone(s.getPhone());
                studentService.updateById(patch);
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("applied", apply);
        data.put("totalStudents", students.size());
        data.put("classChanged", classChanged);
        data.put("phoneChanged", phoneChanged);
        data.put("phoneInvalid", phoneInvalid);
        data.put("classChanges", classChanges);
        data.put("phoneChanges", phoneChanges);
        data.put("invalidPhones", invalidPhones);
        log.info("数据规范化{}：班级 {} 条，手机号 {} 条，非法手机号 {} 条",
                apply ? "执行完成" : "预览", classChanged, phoneChanged, phoneInvalid);
        return data;
    }
}
