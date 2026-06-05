package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.DiscussionTurnMapper;
import com.zhixueban.socrates.model.entity.DiscussionTurnEntity;
import com.zhixueban.socrates.service.DiscussionTurnService;
import org.springframework.stereotype.Service;

/**
 * 讨论轮次服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class DiscussionTurnServiceImpl extends ServiceImpl<DiscussionTurnMapper, DiscussionTurnEntity> implements DiscussionTurnService {
}
