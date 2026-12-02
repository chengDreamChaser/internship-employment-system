package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.internship_system.common.JwtUtils;
import com.example.internship_system.common.LoginContext;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Student;
import com.example.internship_system.entity.Teacher;
import com.example.internship_system.mapper.TeacherMapper;
import com.example.internship_system.service.StudentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录认证接口
 */
@CrossOrigin
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private StudentService studentService;

    @Autowired
    private JwtUtils jwtUtils;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 统一登录：管理员 / 教师 / 学生
     * 请求体：{ username, password, role }
     * role：admin 管理员（也走 teacher 表，role_level=0）、teacher 教师、student 学生
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String username = body.get("username");
        String password = body.get("password");
        String role = body.getOrDefault("role", "student");

        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            return Result.error("请输入账号和密码");
        }
        username = username.trim();

        if ("student".equals(role)) {
            return studentLogin(username, password);
        }
        return teacherLogin(username, password, role);
    }

    /**
     * 教师 / 管理员登录
     */
    private Result<Map<String, Object>> teacherLogin(String username, String password, String role) {
        Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getUsername, username));
        if (teacher == null) {
            return Result.error("账号不存在");
        }
        if (teacher.getStatus() != null && teacher.getStatus() == 0) {
            return Result.error("该账号已被禁用，请联系管理员");
        }
        if (teacher.getPassword() == null || !passwordEncoder.matches(password, teacher.getPassword())) {
            return Result.error("账号或密码错误");
        }

        // role_level = 0 视为管理员，其他为普通教师
        String realRole = (teacher.getRoleLevel() != null && teacher.getRoleLevel() == 0) ? "admin" : "teacher";
        String token = jwtUtils.generate(realRole, teacher.getUsername(), teacher.getName());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("role", realRole);
        data.put("username", teacher.getUsername());
        data.put("name", teacher.getName());
        data.put("roleLevel", teacher.getRoleLevel());
        data.put("classScope", teacher.getClassScope());
        return Result.success(data);
    }

    /**
     * 学生登录
     */
    private Result<Map<String, Object>> studentLogin(String username, String password) {
        Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, username));
        if (student == null) {
            return Result.error("该学号不存在");
        }
        boolean match;
        String dbPwd = student.getPassword();
        if (dbPwd != null && dbPwd.startsWith("$2a$")) {
            match = passwordEncoder.matches(password, dbPwd);
        } else {
            // 明文旧数据兼容，校验成功后自动升级为加密存储
            match = password.equals(dbPwd);
            if (match) {
                student.setPassword(passwordEncoder.encode(password));
                studentService.updateById(student);
            }
        }
        if (!match) {
            return Result.error("密码错误");
        }

        String token = jwtUtils.generate("student", student.getStudentNo(), student.getName());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("role", "student");
        data.put("username", student.getStudentNo());
        data.put("name", student.getName());
        return Result.success(data);
    }

    /**
     * 当前登录信息
     */
    @GetMapping("/info")
    public Result<Map<String, Object>> info() {
        LoginContext.CurrentUser user = LoginContext.get();
        if (user == null) {
            return Result.error("未登录");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("role", user.getRole());
        data.put("no", user.getNo());
        data.put("name", user.getName());
        return Result.success(data);
    }
}
