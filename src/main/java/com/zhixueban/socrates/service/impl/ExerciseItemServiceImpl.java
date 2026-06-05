package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.ExerciseItemMapper;
import com.zhixueban.socrates.model.entity.ExerciseItemEntity;
import com.zhixueban.socrates.service.ExerciseItemService;
import org.springframework.stereotype.Service;

/**
 * 练习题服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class ExerciseItemServiceImpl extends ServiceImpl<ExerciseItemMapper, ExerciseItemEntity> implements ExerciseItemService {
}
