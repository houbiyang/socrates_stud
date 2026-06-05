package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.LearningPlanMapper;
import com.zhixueban.socrates.model.entity.LearningPlanEntity;
import com.zhixueban.socrates.service.LearningPlanService;
import org.springframework.stereotype.Service;

/**
 * 学习规划服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class LearningPlanServiceImpl extends ServiceImpl<LearningPlanMapper, LearningPlanEntity> implements LearningPlanService {
}
