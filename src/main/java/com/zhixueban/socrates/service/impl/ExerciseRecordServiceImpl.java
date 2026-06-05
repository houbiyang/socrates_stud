package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.ExerciseRecordMapper;
import com.zhixueban.socrates.model.entity.ExerciseRecordEntity;
import com.zhixueban.socrates.service.ExerciseRecordService;
import org.springframework.stereotype.Service;

/**
 * 练习记录服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class ExerciseRecordServiceImpl extends ServiceImpl<ExerciseRecordMapper, ExerciseRecordEntity> implements ExerciseRecordService {
}
