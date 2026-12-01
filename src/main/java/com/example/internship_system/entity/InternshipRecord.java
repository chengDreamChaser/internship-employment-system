package com.example.internship_system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("internship_record")
public class InternshipRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;    // 学号
    private String companyName;  // 企业名称
    private String position;     // 实习岗位
    private LocalDate startDate; // 开始日期
    private LocalDate endDate;   // 结束日期
    private Integer status;      // 审核状态：0待审核，1已通过，2已驳回
    private String rejectReason; // 驳回原因
    private LocalDateTime createTime; // 提交时间
}