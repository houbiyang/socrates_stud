package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.ReflectionReportMapper;
import com.zhixueban.socrates.model.entity.ReflectionReportEntity;
import com.zhixueban.socrates.service.ReflectionReportService;
import org.springframework.stereotype.Service;

/**
 * 反思报告服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class ReflectionReportServiceImpl extends ServiceImpl<ReflectionReportMapper, ReflectionReportEntity> implements ReflectionReportService {
}
