package com.example.internship_system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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

    // ======== 数据库无此字段，但联表查询需要 ========
    @TableField(exist = false)
    private String name;

    @TableField(exist = false)
    private String phone;
    // =====================================================

    private String companyName;  // 就业企业
    private String position;     // 就业岗位
    private String city;         // 工作城市（学生填写，用于就业去向地图）

    /** 就业协议/三方协议附件路径 */
    private String attachment;

    /** 附件原始文件名 */
    private String attachmentName;
    private String salary;       // 薪资（字符串，比如 "10k-15k"）
    private LocalDate signDate;  // 签约日期
    private Integer status;      // 审核状态：0待审核，1已通过，2已驳回

    /** 驳回原因 */
    private String rejectReason;

    /** 审核人 */
    private String auditor;

    /** 审核时间 */
    private LocalDateTime auditTime;

    private LocalDateTime createTime;
}
