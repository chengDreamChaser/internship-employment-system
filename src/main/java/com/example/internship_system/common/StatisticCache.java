package com.example.internship_system.common;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.internship_system.mapper.NoticeMapper;
import com.example.internship_system.mapper.StudentMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 统计缓存：首页看板等统计查询比较重，这里做 60 秒缓存，避免学生每次打开页面都全表扫描。
 */
@Slf4j
@Component
@EnableScheduling
public class StatisticCache {

    @Autowired
    private NoticeMapper noticeMapper;

    @Autowired
    private StudentMapper studentMapper;

    private int totalStudents = 0;
    private int noticeCount = 0;

    @PostConstruct
    public void init() {
        refresh();
    }

    @Scheduled(fixedRate = 60_000)
    public void refresh() {
        try {
            Long total = studentMapper.selectCount(new LambdaQueryWrapper<>());
            Long notices = noticeMapper.selectCount(new LambdaQueryWrapper<>());
            totalStudents = total == null ? 0 : total.intValue();
            noticeCount = notices == null ? 0 : notices.intValue();
        } catch (Exception e) {
            log.warn("统计缓存刷新失败：{}", e.getMessage());
        }
    }

    public int getTotalStudents() {
        return totalStudents;
    }

    public int getNoticeCount() {
        return noticeCount;
    }
}
