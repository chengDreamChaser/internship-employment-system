package com.example.internship_system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.internship_system.entity.EmploymentRecord;
import com.example.internship_system.mapper.EmploymentRecordMapper;
import com.example.internship_system.service.EmploymentRecordService;
import org.springframework.stereotype.Service;

@Service
public class EmploymentRecordServiceImpl extends ServiceImpl<EmploymentRecordMapper, EmploymentRecord> implements EmploymentRecordService {
}
