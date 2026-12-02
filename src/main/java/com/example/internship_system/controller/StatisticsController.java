package com.example.internship_system.controller;

import com.example.internship_system.common.ClassNameUtils;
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
     * 按班级的实习就业汇总表。
     * <p>
     * 数据库中可能同时存在「计科一班 / 计科1班 / 计科(一)班」等不同写法，
     * 直接 GROUP BY 原始字符串会把同一个班级拆成多行。
     * 这里在 Java 层用 {@link ClassNameUtils#normalize} 二次合并，
     * 即使有历史脏数据也能正确统计。
     */
    @GetMapping("/classes")
    public Result<List<Map<String, Object>>> classes() {
        List<Map<String, Object>> raw = statisticsMapper.classOverview();

        // 合并后的班级 -> [学生数, 实习通过, 就业通过]
        Map<String, int[]> merged = new LinkedHashMap<>();
        for (Map<String, Object> row : raw) {
            Object rawName = row.get("className");
            String key = ClassNameUtils.normalize(rawName == null ? null : rawName.toString());
            if (key == null) {
                key = "未分班";
            }
            int[] acc = merged.computeIfAbsent(key, k -> new int[3]);
            acc[0] += toInt(row.get("studentCnt"));
            acc[1] += toInt(row.get("internPassCnt"));
            acc[2] += toInt(row.get("employPassCnt"));
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, int[]> e : merged.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("className", e.getKey());
            item.put("studentCnt", e.getValue()[0]);
            item.put("internPassCnt", e.getValue()[1]);
            item.put("employPassCnt", e.getValue()[2]);
            result.add(item);
        }
        // 按班级名排序，保证展示顺序稳定
        result.sort((a, b) -> String.valueOf(a.get("className"))
                .compareTo(String.valueOf(b.get("className"))));
        return Result.success(result);
    }

    private static int toInt(Object v) {
        return v == null ? 0 : ((Number) v).intValue();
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
