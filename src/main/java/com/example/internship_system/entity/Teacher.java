package com.example.internship_system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("teacher")
public class Teacher {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String name;

    /** BCrypt 加密密码，序列化时忽略，避免泄露 */
    @JsonIgnore
    private String password;

    private String phone;

    /** 0 超级管理员，1 普通教师 */
    private Integer roleLevel;

    /** 负责的班级，逗号分隔；为空表示不限 */
    private String classScope;

    /** 1 启用，0 禁用 */
    private Integer status;

    private LocalDateTime createTime;
}
