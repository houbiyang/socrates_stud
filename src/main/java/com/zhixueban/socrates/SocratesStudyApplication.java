package com.zhixueban.socrates;

import com.mybatisflex.spring.boot.MybatisFlexAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 项目启动入口。
 *
 * <p>本类用于启动智学伴 × 苏格拉底后端最小可运行工程骨架。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@SpringBootApplication(exclude = MybatisFlexAutoConfiguration.class)
public class SocratesStudyApplication {

    /**
     * 启动 Spring Boot 应用。
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(SocratesStudyApplication.class, args);
    }
}
