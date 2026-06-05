package com.zhixueban.socrates.mapper;

import com.mybatisflex.core.BaseMapper;
import com.zhixueban.socrates.model.entity.StudentEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学生 Mapper。
 *
 * @author Codex
 * @since 0.0.1
 */
@Mapper
public interface StudentMapper extends BaseMapper<StudentEntity> {
}
