package com.example.internship_system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.internship_system.entity.Company;
import com.example.internship_system.mapper.CompanyMapper;
import com.example.internship_system.service.CompanyService;
import org.springframework.stereotype.Service;

@Service
public class CompanyServiceImpl extends ServiceImpl<CompanyMapper, Company> implements CompanyService {
}