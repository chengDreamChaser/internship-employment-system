package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.common.Result;
import com.example.internship_system.entity.Company;
import com.example.internship_system.service.CompanyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@CrossOrigin
@RestController
@RequestMapping("/company")
public class CompanyController {

    @Autowired
    private CompanyService companyService;

    // 分页查询企业
    @GetMapping("/page")
    public Result<Page<Company>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String companyName) {

        Page<Company> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Company> wrapper = new LambdaQueryWrapper<>();
        if (companyName != null && !companyName.isEmpty()) {
            wrapper.like(Company::getCompanyName, companyName);
        }
        wrapper.orderByDesc(Company::getId);
        return Result.success(companyService.page(page, wrapper));
    }

    // 新增企业
    @PostMapping("/add")
    public Result<String> add(@RequestBody Company company) {
        company.setCreateTime(LocalDateTime.now());
        boolean success = companyService.save(company);
        return success ? Result.success("添加成功") : Result.error("添加失败");
    }

    // 修改企业
    @PutMapping("/update")
    public Result<String> update(@RequestBody Company company) {
        boolean success = companyService.updateById(company);
        return success ? Result.success("修改成功") : Result.error("修改失败");
    }

    // 删除企业
    @DeleteMapping("/delete/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = companyService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }
    // 获取所有企业列表（供前端下拉框选择）
    @GetMapping("/list")
    public Result<java.util.List<Company>> list() {
        return Result.success(companyService.list());
    }
}