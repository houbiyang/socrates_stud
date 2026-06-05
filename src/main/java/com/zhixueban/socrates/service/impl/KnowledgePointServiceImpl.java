package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.KnowledgePointMapper;
import com.zhixueban.socrates.model.entity.KnowledgePointEntity;
import com.zhixueban.socrates.service.KnowledgePointService;
import org.springframework.stereotype.Service;

/**
 * 知识点服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class KnowledgePointServiceImpl extends ServiceImpl<KnowledgePointMapper, KnowledgePointEntity> implements KnowledgePointService {
}
