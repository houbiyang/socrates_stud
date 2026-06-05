package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.KnowledgeRelationMapper;
import com.zhixueban.socrates.model.entity.KnowledgeRelationEntity;
import com.zhixueban.socrates.service.KnowledgeRelationService;
import org.springframework.stereotype.Service;

/**
 * 知识点关系服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class KnowledgeRelationServiceImpl extends ServiceImpl<KnowledgeRelationMapper, KnowledgeRelationEntity> implements KnowledgeRelationService {
}
