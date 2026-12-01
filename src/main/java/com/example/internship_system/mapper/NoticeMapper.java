package com.example.internship_system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.internship_system.entity.Notice;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoticeMapper extends BaseMapper<Notice> {
}