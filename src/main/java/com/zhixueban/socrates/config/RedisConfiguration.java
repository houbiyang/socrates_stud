package com.zhixueban.socrates.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Redis 基础配置。
 *
 * @author Codex
 * @since 0.0.1
 */
@Configuration
public class RedisConfiguration {

    /**
     * 创建字符串类型 Redis 模板。
     *
     * @param redisConnectionFactory Redis 连接工厂
     * @return 字符串类型 Redis 模板
     */
    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory redisConnectionFactory) {
        return new StringRedisTemplate(redisConnectionFactory);
    }
}
