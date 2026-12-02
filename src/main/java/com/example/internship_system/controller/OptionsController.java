package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.internship_system.common.ClassNameUtils;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Student;
import com.example.internship_system.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 下拉选项数据
 */
@CrossOrigin
@RestController
@RequestMapping("/options")
public class OptionsController {

    @Autowired
    private StudentService studentService;

    /**
     * 班级列表：从 student 表里读取并规范化为统一写法后去重
     */
    @GetMapping("/classes")
    public Result<List<String>> classes() {
        List<Student> students = studentService.list(new LambdaQueryWrapper<Student>()
                .select(Student::getClassName)
                .isNotNull(Student::getClassName)
                .ne(Student::getClassName, ""));
        Set<String> set = new LinkedHashSet<>();
        for (Student s : students) {
            String normalized = ClassNameUtils.normalize(s.getClassName());
            if (normalized != null) {
                set.add(normalized);
            }
        }
        List<String> list = new ArrayList<>(set);
        list.sort(String::compareTo);
        return Result.success(list);
    }

    /**
     * 专业列表
     */
    @GetMapping("/majors")
    public Result<List<String>> majors() {
        List<Student> students = studentService.list(new LambdaQueryWrapper<Student>()
                .select(Student::getMajor)
                .isNotNull(Student::getMajor)
                .ne(Student::getMajor, ""));
        Set<String> set = new LinkedHashSet<>();
        for (Student s : students) {
            if (s.getMajor() != null && !s.getMajor().isBlank()) {
                set.add(s.getMajor().trim());
            }
        }
        List<String> list = new ArrayList<>(set);
        list.sort(String::compareTo);
        return Result.success(list);
    }

    /**
     * 工作城市候选列表（学生提交实习/就业时选择，也允许手填）
     */
    @GetMapping("/cities")
    public Result<List<String>> cities() {
        return Result.success(List.of(
                // 直辖市
                "北京", "上海", "天津", "重庆",
                // 广东
                "广州", "深圳", "珠海", "东莞", "佛山", "中山", "惠州",
                // 浙江
                "杭州", "宁波", "温州", "嘉兴", "绍兴", "金华",
                // 江苏
                "南京", "苏州", "无锡", "常州", "南通", "扬州",
                // 湖北（学校所在省）
                "武汉", "宜昌", "襄阳", "黄石", "十堰", "荆州", "孝感", "黄冈",
                // 其他重点城市
                "成都", "西安", "长沙", "郑州", "合肥", "济南", "青岛",
                "福州", "厦门", "南昌", "石家庄", "太原", "沈阳", "大连",
                "长春", "哈尔滨", "南宁", "昆明", "贵阳", "兰州",
                "乌鲁木齐", "呼和浩特", "银川", "西宁", "海口"
        ));
    }
}
