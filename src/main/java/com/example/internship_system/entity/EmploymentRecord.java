package com.example.internship_system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("employment_record")
public class EmploymentRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;    // 学号
    private String companyName;  // 就业企业
    private String position;     // 就业岗位
    private String salary;       // 薪资（字符串，比如 "10k-15k"）
    private LocalDate signDate;  // 签约日期
    private Integer status;      // 审核状态：0待审核，1已通过，2已驳回
    private LocalDateTime createTime;
}