package com.example.internship_system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.internship_system.entity.InternshipRecord;
import com.example.internship_system.mapper.InternshipRecordMapper;
import com.example.internship_system.service.InternshipRecordService;
import org.springframework.stereotype.Service;

@Service
public class InternshipRecordServiceImpl extends ServiceImpl<InternshipRecordMapper, InternshipRecord> implements InternshipRecordService {
}