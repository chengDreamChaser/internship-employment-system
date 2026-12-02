package com.example.internship_system.common;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.internship_system.entity.Student;
import com.example.internship_system.mapper.EmploymentRecordMapper;
import com.example.internship_system.mapper.InternshipRecordMapper;
import com.example.internship_system.mapper.StudentMapper;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 学生实习就业汇总（工作台 / 学生端复用）
 */
public abstract class DashboardSupport {

    @Autowired
    protected InternshipRecordMapper internshipRecordMapper;

    @Autowired
    protected EmploymentRecordMapper employmentRecordMapper;

    @Autowired
    protected StudentMapper studentMapper;

    /**
     * 我的实习就业概览
     */
    public Map<String, Object> mySummary(String studentNo) {
        var interns = internshipRecordMapper.selectRecordWithStudentCount(studentNo).getRecords();
        var employs = employmentRecordMapper.selectRecordWithStudentCount(studentNo).getRecords();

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
        return data;
    }

    /**
     * 学生基本信息（不含密码）
     */
    public Student studentInfo(String studentNo) {
        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, studentNo));
        if (student != null) {
            student.setPassword(null);
        }
        return student;
    }
}
