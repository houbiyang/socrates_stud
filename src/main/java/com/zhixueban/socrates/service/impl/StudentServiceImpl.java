package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.StudentMapper;
import com.zhixueban.socrates.model.entity.StudentEntity;
import com.zhixueban.socrates.service.StudentService;
import org.springframework.stereotype.Service;

/**
 * 学生服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class StudentServiceImpl extends ServiceImpl<StudentMapper, StudentEntity> implements StudentService {
}
