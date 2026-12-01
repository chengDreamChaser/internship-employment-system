package com.example.internship_system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.internship_system.entity.Notice;
import com.example.internship_system.mapper.NoticeMapper;
import com.example.internship_system.service.NoticeService;
import org.springframework.stereotype.Service;

@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice> implements NoticeService {
}