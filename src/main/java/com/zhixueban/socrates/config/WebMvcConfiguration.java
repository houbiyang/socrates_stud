package com.zhixueban.socrates.config;

import com.zhixueban.socrates.security.JwtAuthenticationInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 基础配置。
 *
 * @author Codex
 * @since 0.0.1
 */
@Configuration
public class WebMvcConfiguration implements WebMvcConfigurer {

    /**
     * JWT 认证拦截器。
     */
    private final JwtAuthenticationInterceptor jwtAuthenticationInterceptor;

    public WebMvcConfiguration(JwtAuthenticationInterceptor jwtAuthenticationInterceptor) {
        this.jwtAuthenticationInterceptor = jwtAuthenticationInterceptor;
    }

    /**
     * 注册认证拦截器。
     *
     * @param registry 拦截器注册器
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthenticationInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/health", "/sse/connect/**");
    }
}
