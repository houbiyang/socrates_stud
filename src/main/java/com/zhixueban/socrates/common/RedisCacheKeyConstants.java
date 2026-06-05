package com.zhixueban.socrates.common;

/**
 * Redis 缓存键常量。
 *
 * @author Codex
 * @since 0.0.1
 */
public final class RedisCacheKeyConstants {

    /**
     * 学习会话状态缓存前缀。
     */
    public static final String STUDY_SESSION_STATE_PREFIX = "study:session:state:";

    /**
     * 学习会话共享状态缓存前缀。
     */
    public static final String STUDY_SESSION_SHARED_STATE_PREFIX = "study:session:shared:";

    private RedisCacheKeyConstants() {
    }
}
