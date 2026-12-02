package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.LoginContext;
import com.example.internship_system.common.OperatorLog;
import com.example.internship_system.common.PhoneUtils;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Teacher;
import com.example.internship_system.mapper.TeacherMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 教师账号管理（仅超级管理员可操作）
 */
@CrossOrigin
@RestController
@RequestMapping("/teacher")
public class TeacherController {

    @Autowired
    private TeacherMapper teacherMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 分页查询教师
     */
    @GetMapping("/page")
    public Result<Page<Teacher>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer roleLevel) {

        if (!LoginContext.getOrDefault().isAdmin()) {
            return Result.error("只有超级管理员可以管理教师账号");
        }
        LambdaQueryWrapper<Teacher> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(name)) {
            wrapper.like(Teacher::getName, name);
        }
        if (roleLevel != null) {
            wrapper.eq(Teacher::getRoleLevel, roleLevel);
        }
        wrapper.orderByAsc(Teacher::getRoleLevel).orderByAsc(Teacher::getId);
        return Result.success(teacherMapper.selectPage(new Page<>(pageNum, pageSize), wrapper));
    }

    /**
     * 教师下拉列表（用于评分、审核人等选择）
     */
    @GetMapping("/list")
    public Result<java.util.List<Teacher>> list() {
        return Result.success(teacherMapper.selectList(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getStatus, 1)
                .orderByAsc(Teacher::getId)));
    }

    /**
     * 新增教师
     */
    @PostMapping("/add")
    @OperatorLog(module = "教师管理", action = "新增教师")
    public Result<String> add(@RequestBody Teacher teacher, @RequestParam(defaultValue = "123456") String password) {
        if (!LoginContext.getOrDefault().isAdmin()) {
            return Result.error("只有超级管理员可以管理教师账号");
        }
        if (!StringUtils.hasText(teacher.getUsername()) || !StringUtils.hasText(teacher.getName())) {
            return Result.error("账号和姓名不能为空");
        }
        long same = teacherMapper.selectCount(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getUsername, teacher.getUsername().trim()));
        if (same > 0) {
            return Result.error("账号「" + teacher.getUsername() + "」已存在");
        }
        if (StringUtils.hasText(teacher.getPhone()) && !PhoneUtils.isValid(teacher.getPhone())) {
            return Result.error("联系电话格式不正确");
        }

        teacher.setUsername(teacher.getUsername().trim());
        teacher.setPassword(passwordEncoder.encode(password));
        if (teacher.getRoleLevel() == null) teacher.setRoleLevel(1);
        if (teacher.getStatus() == null) teacher.setStatus(1);
        if (StringUtils.hasText(teacher.getPhone())) {
            teacher.setPhone(PhoneUtils.clean(teacher.getPhone()));
        }
        teacherMapper.insert(teacher);
        return Result.success("新增成功，初始密码：" + password);
    }

    /**
     * 修改教师（不修改密码）
     */
    @PutMapping("/update")
    @OperatorLog(module = "教师管理", action = "修改教师")
    public Result<String> update(@RequestBody Teacher teacher) {
        if (!LoginContext.getOrDefault().isAdmin()) {
            return Result.error("只有超级管理员可以管理教师账号");
        }
        if (teacher.getId() == null) return Result.error("缺少教师 id");
        Teacher origin = teacherMapper.selectById(teacher.getId());
        if (origin == null) return Result.error("教师不存在");
        // 防止把最后一个超级管理员降级
        if (origin.getRoleLevel() != null && origin.getRoleLevel() == 0
                && teacher.getRoleLevel() != null && teacher.getRoleLevel() != 0) {
            long adminCount = teacherMapper.selectCount(new LambdaQueryWrapper<Teacher>()
                    .eq(Teacher::getRoleLevel, 0));
            if (adminCount <= 1) {
                return Result.error("系统至少需要保留一个超级管理员");
            }
        }
        // 不允许通过接口改密码
        teacher.setPassword(null);
        if (StringUtils.hasText(teacher.getPhone())) {
            if (!PhoneUtils.isValid(teacher.getPhone())) {
                return Result.error("联系电话格式不正确");
            }
            teacher.setPhone(PhoneUtils.clean(teacher.getPhone()));
        }
        teacherMapper.updateById(teacher);
        return Result.success("修改成功");
    }

    /**
     * 重置教师密码
     */
    @PutMapping("/resetPassword/{id}")
    @OperatorLog(module = "教师管理", action = "重置教师密码")
    public Result<String> resetPassword(@PathVariable Long id) {
        if (!LoginContext.getOrDefault().isAdmin()) {
            return Result.error("只有超级管理员可以管理教师账号");
        }
        Teacher t = teacherMapper.selectById(id);
        if (t == null) return Result.error("教师不存在");
        Teacher patch = new Teacher();
        patch.setId(id);
        patch.setPassword(passwordEncoder.encode("123456"));
        teacherMapper.updateById(patch);
        return Result.success("密码已重置为 123456");
    }

    /**
     * 启用 / 禁用
     */
    @PutMapping("/status/{id}")
    @OperatorLog(module = "教师管理", action = "启停教师账号")
    public Result<String> status(@PathVariable Long id, @RequestParam Integer status) {
        if (!LoginContext.getOrDefault().isAdmin()) {
            return Result.error("只有超级管理员可以管理教师账号");
        }
        Teacher t = teacherMapper.selectById(id);
        if (t == null) return Result.error("教师不存在");
        if (t.getRoleLevel() != null && t.getRoleLevel() == 0 && status != null && status == 0) {
            return Result.error("不能禁用超级管理员账号");
        }
        Teacher patch = new Teacher();
        patch.setId(id);
        patch.setStatus(status);
        teacherMapper.updateById(patch);
        return Result.success(status != null && status == 1 ? "已启用" : "已禁用");
    }

    /**
     * 删除教师
     */
    @DeleteMapping("/delete/{id}")
    @OperatorLog(module = "教师管理", action = "删除教师")
    public Result<String> delete(@PathVariable Long id) {
        if (!LoginContext.getOrDefault().isAdmin()) {
            return Result.error("只有超级管理员可以管理教师账号");
        }
        Teacher t = teacherMapper.selectById(id);
        if (t == null) return Result.error("教师不存在");
        if (t.getRoleLevel() != null && t.getRoleLevel() == 0) {
            return Result.error("超级管理员账号不能删除");
        }
        teacherMapper.deleteById(id);
        return Result.success("删除成功");
    }

    /**
     * 当前登录教师修改自己的密码
     */
    @PutMapping("/changePassword")
    public Result<String> changePassword(@RequestBody java.util.Map<String, String> body) {
        LoginContext.CurrentUser user = LoginContext.get();
        if (user == null) return Result.error("请先登录");
        String oldPwd = body.get("oldPassword");
        String newPwd = body.get("newPassword");
        if (!StringUtils.hasText(oldPwd) || !StringUtils.hasText(newPwd)) {
            return Result.error("请填写原密码和新密码");
        }
        if (newPwd.length() < 6) return Result.error("新密码至少 6 位");
        Teacher t = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getUsername, user.getNo()));
        if (t == null) return Result.error("账号不存在");
        if (!passwordEncoder.matches(oldPwd, t.getPassword())) {
            return Result.error("原密码错误");
        }
        Teacher patch = new Teacher();
        patch.setId(t.getId());
        patch.setPassword(passwordEncoder.encode(newPwd));
        teacherMapper.updateById(patch);
        return Result.success("密码修改成功，请重新登录");
    }
}
