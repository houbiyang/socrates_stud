package com.zhixueban.socrates.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置属性。
 *
 * @author Codex
 * @since 0.0.1
 */
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /**
     * 签发者。
     */
    private String issuer;

    /**
     * 密钥。
     */
    private String secret;

    /**
     * 过期秒数。
     */
    private long expireSeconds;

    /**
     * 获取签发者。
     *
     * @return 签发者
     */
    public String getIssuer() {
        return issuer;
    }

    /**
     * 设置签发者。
     *
     * @param issuer 签发者
     */
    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    /**
     * 获取密钥。
     *
     * @return 密钥
     */
    public String getSecret() {
        return secret;
    }

    /**
     * 设置密钥。
     *
     * @param secret 密钥
     */
    public void setSecret(String secret) {
        this.secret = secret;
    }

    /**
     * 获取过期秒数。
     *
     * @return 过期秒数
     */
    public long getExpireSeconds() {
        return expireSeconds;
    }

    /**
     * 设置过期秒数。
     *
     * @param expireSeconds 过期秒数
     */
    public void setExpireSeconds(long expireSeconds) {
        this.expireSeconds = expireSeconds;
    }
}
