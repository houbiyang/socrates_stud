package com.zhixueban.socrates.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zhixueban.socrates.mapper.ResourceBundleMapper;
import com.zhixueban.socrates.model.entity.ResourceBundleEntity;
import com.zhixueban.socrates.service.ResourceBundleService;
import org.springframework.stereotype.Service;

/**
 * 资源包服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class ResourceBundleServiceImpl extends ServiceImpl<ResourceBundleMapper, ResourceBundleEntity> implements ResourceBundleService {
}
