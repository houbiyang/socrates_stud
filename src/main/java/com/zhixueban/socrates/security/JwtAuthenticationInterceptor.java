package com.zhixueban.socrates.security;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.zhixueban.socrates.common.ApiResponse;
import com.zhixueban.socrates.model.enums.ResponseCodeEnum;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 认证拦截器。
 *
 * <p>本轮仅提供认证骨架，不对未标记接口执行拦截。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class JwtAuthenticationInterceptor implements HandlerInterceptor {

    /**
     * 认证请求头名称。
     */
    private static final String AUTHORIZATION_HEADER = "Authorization";

    /**
     * 令牌前缀。
     */
    private static final String BEARER_PREFIX = "Bearer ";

    /**
     * 当前学生编号属性名。
     */
    public static final String CURRENT_STUDENT_ID_ATTRIBUTE = "currentStudentId";

    /**
     * JWT 工具类。
     */
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * JSON 序列化工具。
     */
    private final ObjectMapper objectMapper;

    public JwtAuthenticationInterceptor(JwtTokenProvider jwtTokenProvider, ObjectMapper objectMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行认证预处理。
     *
     * @param request 当前请求
     * @param response 当前响应
     * @param handler 当前处理器
     * @return 是否继续执行
     * @throws Exception 处理异常
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        if (!requiresLogin(handlerMethod)) {
            return true;
        }

        String authorization = request.getHeader(AUTHORIZATION_HEADER);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            writeUnauthorizedResponse(response);
            return false;
        }

        String token = authorization.substring(BEARER_PREFIX.length());
        try {
            DecodedJWT decodedJwt = jwtTokenProvider.verifyToken(token);
            request.setAttribute(CURRENT_STUDENT_ID_ATTRIBUTE, jwtTokenProvider.getStudentId(decodedJwt));
            return true;
        } catch (Exception exception) {
            writeUnauthorizedResponse(response);
            return false;
        }
    }

    /**
     * 判断当前接口是否需要登录。
     *
     * @param handlerMethod 控制器方法
     * @return 是否需要登录
     */
    private boolean requiresLogin(HandlerMethod handlerMethod) {
        return AnnotatedElementUtils.hasAnnotation(handlerMethod.getMethod(), RequireLogin.class)
                || AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), RequireLogin.class);
    }

    /**
     * 输出未认证响应。
     *
     * @param response 当前响应
     * @throws Exception 输出异常
     */
    private void writeUnauthorizedResponse(HttpServletResponse response) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.failure(ResponseCodeEnum.UNAUTHORIZED.getCode(), ResponseCodeEnum.UNAUTHORIZED.getMessage())
        ));
    }
}
