package com.zhixueban.socrates.common;

import com.zhixueban.socrates.model.enums.ResponseCodeEnum;

/**
 * 统一接口响应对象。
 *
 * @param <T> 响应数据类型
 * @author Codex
 * @since 0.0.1
 */
public class ApiResponse<T> {

    /**
     * 响应码。
     */
    private final String code;

    /**
     * 响应消息。
     */
    private final String message;

    /**
     * 响应数据。
     */
    private final T data;

    private ApiResponse(String code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 构建成功响应。
     *
     * @param data 响应数据
     * @param <T> 响应数据类型
     * @return 成功响应
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(ResponseCodeEnum.SUCCESS.getCode(), ResponseCodeEnum.SUCCESS.getMessage(), data);
    }

    /**
     * 构建失败响应。
     *
     * @param code 响应码
     * @param message 响应消息
     * @param <T> 响应数据类型
     * @return 失败响应
     */
    public static <T> ApiResponse<T> failure(String code, String message) {
        return new ApiResponse<>(code, message, null);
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

    /**
     * 获取响应数据。
     *
     * @return 响应数据
     */
    public T getData() {
        return data;
    }
}
