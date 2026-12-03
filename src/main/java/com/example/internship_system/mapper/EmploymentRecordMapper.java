package com.example.internship_system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.entity.EmploymentRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EmploymentRecordMapper extends BaseMapper<EmploymentRecord> {

    // 联表分页查询：带出姓名和电话，支持按关键词（姓名/学号）、企业、状态筛选
    @Select("<script>" +
            "SELECT e.*, s.name, s.phone FROM employment_record e " +
            "LEFT JOIN student s ON e.student_no = s.student_no " +
            "<where>" +
            "  <if test='keyword != null and keyword != \"\"'>" +
            "    AND (e.student_no LIKE CONCAT('%', #{keyword}, '%')" +
            "         OR s.name LIKE CONCAT('%', #{keyword}, '%'))" +
            "  </if>" +
            "  <if test='studentNo != null and studentNo != \"\"'> AND e.student_no = #{studentNo} </if>" +
            "  <if test='companyName != null and companyName != \"\"'> AND e.company_name LIKE CONCAT('%', #{companyName}, '%') </if>" +
            "  <if test='status != null'> AND e.status = #{status} </if>" +
            "</where>" +
            " ORDER BY e.create_time DESC" +
            "</script>")
    IPage<EmploymentRecord> selectRecordWithStudent(Page<EmploymentRecord> page,
                                                    @Param("keyword") String keyword,
                                                    @Param("studentNo") String studentNo,
                                                    @Param("companyName") String companyName,
                                                    @Param("status") Integer status);

    /**
     * 兼容旧调用：按学号精确查询
     */
    default IPage<EmploymentRecord> selectRecordWithStudent(Page<EmploymentRecord> page,
                                                           String studentNo,
                                                           String companyName,
                                                           Integer status) {
        return selectRecordWithStudent(page, null, studentNo, companyName, status);
    }

    /**
     * 学生概览统计用：只取该学生全部记录
     */
    default IPage<EmploymentRecord> selectRecordWithStudentCount(String studentNo) {
        return selectRecordWithStudent(new Page<>(1, 500), null, studentNo, null, null);
    }
}
