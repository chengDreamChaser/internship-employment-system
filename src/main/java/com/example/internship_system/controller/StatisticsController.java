package com.example.internship_system.controller;

import com.example.internship_system.common.Result;
import com.example.internship_system.common.StatusConstants;
import com.example.internship_system.mapper.StatisticsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据统计看板（管理员 / 教师）
 */
@CrossOrigin
@RestController
@RequestMapping("/statistics")
public class StatisticsController {

    @Autowired
    private StatisticsMapper statisticsMapper;

    /**
     * 顶部指标卡：学生总数、实习通过数、就业落实数、待审核数、落实率
     */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        int total = statisticsMapper.totalStudents();
        int placed = statisticsMapper.placedStudentCount();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalStudents", total);
        data.put("internPass", statisticsMapper.approvedInternshipCount());
        data.put("employPass", statisticsMapper.approvedEmploymentCount());
        data.put("pending", statisticsMapper.pendingInternshipCount() + statisticsMapper.pendingEmploymentCount());
        data.put("placedStudents", placed);
        // 落实率百分比，保留一位小数
        data.put("placedRate", total == 0 ? 0.0 : Math.round(placed * 1000.0 / total) / 10.0);
        return Result.success(data);
    }

    /**
     * 图表数据：实习状态饼图、就业状态饼图、专业去向柱状图、企业 TOP10、月度趋势
     */
    @GetMapping("/charts")
    public Result<Map<String, Object>> charts() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("internshipStatus", withStatusName(statisticsMapper.internshipStatusDist()));
        data.put("employmentStatus", withStatusName(statisticsMapper.employmentStatusDist()));
        data.put("employByMajor", statisticsMapper.employByMajor());
        data.put("topInternCompanies", statisticsMapper.topInternCompanies());
        data.put("internshipTrend", statisticsMapper.internshipTrend());
        return Result.success(data);
    }

    /**
     * 按班级的实习就业汇总表
     */
    @GetMapping("/classes")
    public Result<List<Map<String, Object>>> classes() {
        return Result.success(statisticsMapper.classOverview());
    }

    /**
     * 把 status 数字转成中文，并把 value / status 转成 int（防止驱动返回 Long）
     */
    private List<Map<String, Object>> withStatusName(List<Map<String, Object>> raw) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : raw) {
            Object status = row.get("status");
            Object value = row.get("value");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", StatusConstants.label(status == null ? null : ((Number) status).intValue()));
            item.put("value", value == null ? 0 : ((Number) value).intValue());
            result.add(item);
        }
        return result;
    }
}
