package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.DiagnosisReportMapper;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.service.DiagnosisReportService;
import org.springframework.stereotype.Service;

/**
 * 诊断报告服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class DiagnosisReportServiceImpl extends ServiceImpl<DiagnosisReportMapper, DiagnosisReportEntity> implements DiagnosisReportService {
}
