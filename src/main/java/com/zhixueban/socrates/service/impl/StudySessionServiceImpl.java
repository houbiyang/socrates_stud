package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.StudySessionMapper;
import com.zhixueban.socrates.model.entity.StudySessionEntity;
import com.zhixueban.socrates.service.StudySessionService;
import org.springframework.stereotype.Service;

/**
 * 学习会话服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class StudySessionServiceImpl extends ServiceImpl<StudySessionMapper, StudySessionEntity> implements StudySessionService {
}
