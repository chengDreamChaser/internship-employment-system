package com.example.internship_system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.entity.InternshipRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface InternshipRecordMapper extends BaseMapper<InternshipRecord> {

    // 联表分页查询（带出姓名和电话）
    @Select("<script>" +
            "SELECT i.*, s.name, s.phone FROM internship_record i " +
            "LEFT JOIN student s ON i.student_no = s.student_no " +
            "<where>" +
            "  <if test='studentNo != null and studentNo != \"\"'> AND i.student_no = #{studentNo} </if>" +
            "  <if test='status != null'> AND i.status = #{status} </if>" +
            "</where>" +
            " ORDER BY i.create_time DESC" +
            "</script>")
    IPage<InternshipRecord> selectRecordWithName(Page<InternshipRecord> page,
                                                 @Param("studentNo") String studentNo,
                                                 @Param("status") Integer status);

    /**
     * 兼容旧调用：只按学号查询
     */
    default IPage<InternshipRecord> selectRecordWithName(Page<InternshipRecord> page, String studentNo) {
        return selectRecordWithName(page, studentNo, null);
    }

    /**
     * 学生概览统计用：只取该学生全部记录
     */
    default IPage<InternshipRecord> selectRecordWithStudentCount(String studentNo) {
        return selectRecordWithName(new Page<>(1, 500), studentNo, null);
    }
}
