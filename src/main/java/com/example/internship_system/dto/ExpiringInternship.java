package com.example.internship_system.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 实习到期提醒视图对象
 */
@Data
public class ExpiringInternship {
    private Long id;
    private String studentNo;
    private String name;
    private String phone;
    private String companyName;
    private String position;
    private LocalDate startDate;
    private LocalDate endDate;
    /** 剩余天数（越大越安全，0 表示今天到期，负数表示已过期） */
    private Long daysLeft;
    /** 是否已经提交实习总结 */
    private Boolean summarySubmitted;
}
