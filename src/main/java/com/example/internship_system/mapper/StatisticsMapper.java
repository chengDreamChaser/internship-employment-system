package com.example.internship_system.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 统计看板专用 Mapper：只做聚合查询，返回 Map 便于前端直接使用
 */
@Mapper
public interface StatisticsMapper {

    @Select("SELECT COUNT(*) FROM student")
    int totalStudents();

    @Select("SELECT COUNT(*) FROM internship_record WHERE status = 1")
    int approvedInternshipCount();

    @Select("SELECT COUNT(*) FROM employment_record WHERE status = 1")
    int approvedEmploymentCount();

    @Select("SELECT COUNT(*) FROM internship_record WHERE status = 0")
    int pendingInternshipCount();

    @Select("SELECT COUNT(*) FROM employment_record WHERE status = 0")
    int pendingEmploymentCount();

    /** 学业落实率：有“实习通过”或“就业通过”记录的学生人数 */
    @Select("SELECT COUNT(DISTINCT student_no) FROM (" +
            " SELECT student_no FROM internship_record WHERE status = 1" +
            " UNION" +
            " SELECT student_no FROM employment_record WHERE status = 1" +
            ") t")
    int placedStudentCount();

    /** 实习审核状态分布：[{name, value}] */
    @Select("SELECT status AS status, COUNT(*) AS value FROM internship_record GROUP BY status")
    List<Map<String, Object>> internshipStatusDist();

    /** 就业审核状态分布：[{name, value}] */
    @Select("SELECT status AS status, COUNT(*) AS value FROM employment_record GROUP BY status")
    List<Map<String, Object>> employmentStatusDist();

    /** 各专业就业通过人数（就业去向分析） */
    @Select("SELECT IFNULL(s.major, '未填写') AS name, COUNT(DISTINCT e.student_no) AS value" +
            " FROM employment_record e LEFT JOIN student s ON e.student_no = s.student_no" +
            " WHERE e.status = 1 GROUP BY IFNULL(s.major, '未填写') ORDER BY value DESC")
    List<Map<String, Object>> employByMajor();

    /** 实习企业 TOP10 */
    @Select("SELECT company_name AS name, COUNT(*) AS value FROM internship_record" +
            " WHERE status = 1 GROUP BY company_name ORDER BY value DESC LIMIT 10")
    List<Map<String, Object>> topInternCompanies();

    /** 近 12 个月实习提交趋势 */
    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m') AS name, COUNT(*) AS value" +
            " FROM internship_record WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 12 MONTH)" +
            " GROUP BY name ORDER BY name")
    List<Map<String, Object>> internshipTrend();

    /** 按班级统计：学生数 / 实习通过 / 就业通过 */
    @Select("SELECT IFNULL(s.class_name, '未分班') AS className," +
            " COUNT(DISTINCT s.student_no) AS studentCnt," +
            " COUNT(DISTINCT CASE WHEN i.status = 1 THEN i.student_no END) AS internPassCnt," +
            " COUNT(DISTINCT CASE WHEN e.status = 1 THEN e.student_no END) AS employPassCnt" +
            " FROM student s" +
            " LEFT JOIN internship_record i ON s.student_no = i.student_no" +
            " LEFT JOIN employment_record e ON s.student_no = e.student_no" +
            " GROUP BY IFNULL(s.class_name, '未分班') ORDER BY className")
    List<Map<String, Object>> classOverview();
}
