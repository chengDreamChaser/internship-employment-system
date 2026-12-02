package com.example.internship_system.controller;

import com.example.internship_system.common.DashboardSupport;
import com.example.internship_system.common.Result;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 学生端公共接口：
 * - 我的实习就业概览
 * - 个人信息（个人中心可复用）
 */
@CrossOrigin
@RestController
@RequestMapping("/portal")
public class PortalController extends DashboardSupport {

    /**
     * 我的实习就业概览
     */
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(@RequestParam String studentNo) {
        return Result.success(mySummary(studentNo));
    }

    /**
     * 学生基本信息（不返回密码）
     */
    @GetMapping("/student")
    public Result<Object> student(@RequestParam String studentNo) {
        var student = studentInfo(studentNo);
        if (student == null) {
            return Result.error("未找到该学生");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("student", student);
        return Result.success(data);
    }
}
