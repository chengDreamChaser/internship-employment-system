package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.ClassNameUtils;
import com.example.internship_system.common.PhoneUtils;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Student;
import com.example.internship_system.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin
@RestController
@RequestMapping("/student")
public class StudentController {

    @Autowired
    private StudentService studentService;

    // 引入加密工具
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // 分页查询 / 登录校验
    @GetMapping("/page")
    public Result<Page<Student>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String password) { // 登录时传密码用于校验

        // 如果同时传了学号和密码，说明是登录请求
        if (studentNo != null && password != null) {
            Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                    .eq(Student::getStudentNo, studentNo));
            if (student != null) {
                boolean isMatch = false;
                // 判断数据库里的密码是不是 BCrypt 加密格式（以 $2a$ 开头）
                if (student.getPassword() != null && student.getPassword().startsWith("$2a$")) {
                    isMatch = passwordEncoder.matches(password, student.getPassword());
                } else {
                    // 明文格式，直接比对（旧数据兼容）
                    isMatch = password.equals(student.getPassword());
                    // 如果是旧数据且密码正确，顺手把它更新成加密格式
                    if (isMatch) {
                        student.setPassword(passwordEncoder.encode(password));
                        studentService.updateById(student);
                    }
                }

                if (!isMatch) {
                    return Result.error("密码错误");
                }
            } else {
                return Result.error("该学号不存在");
            }
        }

        Page<Student> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        // 姓名、学号都做模糊匹配；任一命中即可（搜索框输入什么都能查）
        if (StringUtils.hasText(name) || StringUtils.hasText(studentNo)) {
            String keyword = StringUtils.hasText(name) ? name.trim() : studentNo.trim();
            wrapper.and(w -> w.like(Student::getName, keyword)
                    .or().like(Student::getStudentNo, keyword));
        }
        wrapper.orderByDesc(Student::getId);
        return Result.success(studentService.page(page, wrapper));
    }

    // 新增学生（默认密码加密）
    @PostMapping("/add")
    public Result<String> add(@RequestBody Student student) {
        if (!StringUtils.hasText(student.getStudentNo()) || !StringUtils.hasText(student.getName())) {
            return Result.error("学号和姓名不能为空");
        }
        // 学号唯一
        long sameNo = studentService.count(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, student.getStudentNo().trim()));
        if (sameNo > 0) {
            return Result.error("学号 " + student.getStudentNo() + " 已存在");
        }

        // 手机号：允许为空；不为空时必须合法，并统一去掉空格/横杠
        if (!PhoneUtils.isBlank(student.getPhone())) {
            if (!PhoneUtils.isValid(student.getPhone())) {
                return Result.error("手机号格式不正确：应为 11 位手机号，或 027-12345678 这类固定电话");
            }
            student.setPhone(PhoneUtils.clean(student.getPhone()));
        } else {
            student.setPhone(null);
        }

        // 班级名称统一：一班 / 1班 / 计科一班 → 计科1班
        student.setClassName(ClassNameUtils.normalize(student.getClassName()));
        if (StringUtils.hasText(student.getMajor())) {
            student.setMajor(student.getMajor().trim());
        }

        String rawPwd = (student.getPassword() == null || student.getPassword().isEmpty()) ? "123456" : student.getPassword();
        student.setPassword(passwordEncoder.encode(rawPwd)); // 加密存储
        boolean success = studentService.save(student);
        return success ? Result.success("新增成功") : Result.error("新增失败");
    }

    // 批量导入（默认密码加密）
    @PostMapping("/batchAdd")
    public Result<String> batchAdd(@RequestBody List<Student> studentList) {
        if (studentList == null || studentList.isEmpty()) return Result.error("导入数据为空");
        int successCount = 0;
        int skipCount = 0;
        for (Student student : studentList) {
            try {
                if (!StringUtils.hasText(student.getStudentNo())) {
                    skipCount++;
                    continue;
                }
                Student exist = studentService.getOne(new LambdaQueryWrapper<Student>()
                        .eq(Student::getStudentNo, student.getStudentNo().trim()));
                if (exist != null) {
                    skipCount++;
                    continue;
                }
                // 手机号不合法时置空而不是整行丢弃，保证名单能导入
                if (PhoneUtils.isBlank(student.getPhone())) {
                    student.setPhone(null);
                } else if (PhoneUtils.isValid(student.getPhone())) {
                    student.setPhone(PhoneUtils.clean(student.getPhone()));
                } else {
                    student.setPhone(null);
                }
                student.setClassName(ClassNameUtils.normalize(student.getClassName()));
                student.setPassword(passwordEncoder.encode("123456")); // 加密
                studentService.save(student);
                successCount++;
            } catch (Exception e) {
                skipCount++;
            }
        }
        String msg = "成功导入 " + successCount + " 条数据";
        if (skipCount > 0) {
            msg += "，跳过 " + skipCount + " 条（学号重复、为空或格式异常）";
        }
        return Result.success(msg);
    }

    // 管理员修改
    @PutMapping("/update")
    public Result<String> update(@RequestBody Student student) {
        if (student.getId() == null) return Result.error("缺少学生 id");
        if (!PhoneUtils.isBlank(student.getPhone())) {
            if (!PhoneUtils.isValid(student.getPhone())) {
                return Result.error("手机号格式不正确：应为 11 位手机号，或 027-12345678 这类固定电话");
            }
            student.setPhone(PhoneUtils.clean(student.getPhone()));
        } else {
            student.setPhone(null);
        }
        student.setClassName(ClassNameUtils.normalize(student.getClassName()));
        // 管理员编辑不修改密码
        student.setPassword(null);
        boolean success = studentService.updateById(student);
        return success ? Result.success("修改成功") : Result.error("修改失败");
    }

    // 管理员删除
    @DeleteMapping("/delete/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = studentService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    // 获取当前登录学生的个人信息
    @GetMapping("/info/{studentNo}")
    public Result<Student> getInfo(@PathVariable String studentNo) {
        Student student = studentService.getOne(new LambdaQueryWrapper<Student>().eq(Student::getStudentNo, studentNo));
        if (student != null) {
            student.setPassword(null); // 不传密码
            return Result.success(student);
        }
        return Result.error("找不到该学生信息");
    }

    // 学生修改自己的个人信息（密码直接加密生效）
    @PutMapping("/updateInfo")
    public Result<String> updateInfo(@RequestBody Student student) {
        Student origin = studentService.getById(student.getId());
        if (origin == null) return Result.error("学生不存在");

        // 1. 密码：如果填了，加密后直接生效
        if (student.getPassword() != null && !student.getPassword().trim().isEmpty()) {
            origin.setPassword(passwordEncoder.encode(student.getPassword())); // 加密
        }

        // 2. 手机号：校验格式后，如果变了，存入待审核字段
        String incomingPhone = student.getPhone();
        if (!PhoneUtils.isBlank(incomingPhone)) {
            if (!PhoneUtils.isValid(incomingPhone)) {
                return Result.error("手机号格式不正确：应为 11 位手机号");
            }
            incomingPhone = PhoneUtils.clean(incomingPhone);
            if (!incomingPhone.equals(origin.getPhone())) {
                origin.setPendingPhone(incomingPhone);
            }
        }

        studentService.updateById(origin);
        return Result.success("保存成功！密码已生效，修改手机号需等待老师审核。");
    }

    // ================= 老师审核接口 =================

    @GetMapping("/auditList")
    public Result<List<Student>> auditList() {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        wrapper.isNotNull(Student::getPendingPhone);
        return Result.success(studentService.list(wrapper));
    }

    @PutMapping("/auditPass/{id}")
    public Result<String> auditPass(@PathVariable Long id) {
        Student origin = studentService.getById(id);
        if (origin == null) return Result.error("学生不存在");
        if (origin.getPendingPhone() == null) return Result.error("该申请已处理，请勿重复操作！");
        // 兜底：历史脏数据里的待审核手机号如果格式不对，拒绝通过
        if (!PhoneUtils.isValid(origin.getPendingPhone())) {
            return Result.error("待审核的手机号格式不正确，已驳回，请让学生重新提交");
        }

        LambdaUpdateWrapper<Student> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Student::getId, id)
                .set(Student::getPhone, origin.getPendingPhone())
                .set(Student::getPendingPhone, null);

        studentService.update(updateWrapper);
        return Result.success("审核通过，手机号已更新");
    }

    @PutMapping("/auditReject/{id}")
    public Result<String> auditReject(@PathVariable Long id) {
        Student origin = studentService.getById(id);
        if (origin == null) return Result.error("学生不存在");
        if (origin.getPendingPhone() == null) return Result.error("该申请已处理，请勿重复操作！");

        LambdaUpdateWrapper<Student> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Student::getId, id).set(Student::getPendingPhone, null);

        studentService.update(updateWrapper);
        return Result.success("已驳回修改申请");
    }

    // 管理员重置密码
    @PutMapping("/resetPassword/{id}")
    public Result<String> resetPassword(@PathVariable Long id) {
        Student student = studentService.getById(id);
        if (student == null) return Result.error("学生不存在");

        LambdaUpdateWrapper<Student> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Student::getId, id)
                .set(Student::getPassword, passwordEncoder.encode("123456")); // 加密重置

        studentService.update(updateWrapper);
        return Result.success("密码已重置为 123456");
    }
}
