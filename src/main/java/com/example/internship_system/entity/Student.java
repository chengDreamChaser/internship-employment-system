package com.example.internship_system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("student")
public class Student {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;
    private String name;
    private Integer gender;
    private String major;
    private String className;
    private String phone;
    private String password;       // 登录密码
    private String pendingPhone;   // 待审核手机号
    private LocalDateTime createTime;
}