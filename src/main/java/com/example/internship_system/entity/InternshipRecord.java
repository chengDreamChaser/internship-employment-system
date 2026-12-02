package com.example.internship_system.entity;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("internship_record")
public class InternshipRecord {
    @TableId(type = IdType.AUTO)
    @ExcelProperty("记录ID")
    private Long id;

    @ExcelProperty("学号")
    private String studentNo;

    // ======== 数据库无此字段，但联表查询需要 ========
    @TableField(exist = false)
    @ExcelProperty("学生姓名")
    private String name;

    @TableField(exist = false)
    @ExcelProperty("联系电话")
    private String phone;
    // =====================================================

    @ExcelProperty("实习企业")
    private String companyName;

    @ExcelProperty("实习岗位")
    private String position;

    /** 工作城市（学生填写，用于就业去向地图） */
    @ExcelProperty("工作城市")
    private String city;

    @ExcelProperty("开始日期")
    private LocalDate startDate;

    @ExcelProperty("结束日期")
    private LocalDate endDate;

    @ExcelProperty("审核状态")
    private Integer status;

    @ExcelProperty("驳回原因")
    private String rejectReason;

    /** 审核人 */
    @ExcelProperty("审核人")
    private String auditor;

    /** 审核时间 */
    @ExcelProperty("审核时间")
    private LocalDateTime auditTime;

    /** 学生实习总结 */
    private String summary;

    /** 实习证明附件路径 */
    @ExcelIgnore
    private String attachment;

    /** 附件原始文件名（用于前端展示） */
    @ExcelIgnore
    private String attachmentName;

    /** 总结提交时间 */
    private LocalDateTime summaryTime;

    /** 成绩（0-100） */
    private BigDecimal score;

    /** 等级：优/良/中/及格/不及格 */
    private String scoreLevel;

    /** 评语 */
    private String scoreComment;

    /** 评分时间 */
    private LocalDateTime scoreTime;

    /** 评分教师 */
    private String scorer;

    @ExcelProperty("提交时间")
    private LocalDateTime createTime;
}
