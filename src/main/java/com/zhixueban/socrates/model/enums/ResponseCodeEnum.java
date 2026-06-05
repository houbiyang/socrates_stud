package com.zhixueban.socrates.model.enums;

/**
 * 通用响应码枚举。
 *
 * @author Codex
 * @since 0.0.1
 */
public enum ResponseCodeEnum {

    /**
     * 成功。
     */
    SUCCESS("200", "成功"),

    /**
     * 未认证。
     */
    UNAUTHORIZED("401", "未认证或认证信息无效");

    /**
     * 响应码。
     */
    private final String code;

    /**
     * 响应消息。
     */
    private final String message;

    ResponseCodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 获取响应码。
     *
     * @return 响应码
     */
    public String getCode() {
        return code;
    }

    /**
     * 获取响应消息。
     *
     * @return 响应消息
     */
    public String getMessage() {
        return message;
    }
}
