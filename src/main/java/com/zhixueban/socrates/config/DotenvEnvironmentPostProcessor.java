package com.zhixueban.socrates.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 根目录 .env 文件环境变量加载器。
 *
 * <p>仅加载 AI 相关配置，避免 .env 中其他内容意外覆盖系统配置。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    /**
     * 属性源名称。
     */
    private static final String PROPERTY_SOURCE_NAME = "rootDotenvAiProperties";

    /**
     * AI 配置前缀。
     */
    private static final List<String> SUPPORTED_PREFIXES = List.of("AI_", "DEEPSEEK_", "KIMI_");

    /**
     * 加载根目录 .env 文件。
     *
     * @param environment Spring 环境
     * @param application Spring 应用
     */
    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path dotenvPath = Path.of(".env");
        if (!Files.isRegularFile(dotenvPath)) {
            return;
        }
        Map<String, Object> dotenvProperties = readDotenv(dotenvPath);
        if (!dotenvProperties.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, dotenvProperties));
        }
    }

    /**
     * 返回执行顺序。
     *
     * @return 执行顺序
     */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private Map<String, Object> readDotenv(Path dotenvPath) {
        Map<String, Object> properties = new LinkedHashMap<>();
        try {
            for (String line : Files.readAllLines(dotenvPath, StandardCharsets.UTF_8)) {
                parseLine(line, properties);
            }
        } catch (IOException exception) {
            return Map.of();
        }
        return properties;
    }

    private void parseLine(String line,
                           Map<String, Object> properties) {
        String trimmedLine = line == null ? "" : line.trim();
        if (trimmedLine.isEmpty() || trimmedLine.startsWith("#")) {
            return;
        }
        int separatorIndex = trimmedLine.indexOf('=');
        if (separatorIndex <= 0) {
            return;
        }
        String key = trimmedLine.substring(0, separatorIndex).trim();
        if (!isSupportedKey(key)) {
            return;
        }
        String value = trimmedLine.substring(separatorIndex + 1).trim();
        properties.put(key, unwrap(value));
    }

    private boolean isSupportedKey(String key) {
        for (String prefix : SUPPORTED_PREFIXES) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private String unwrap(String value) {
        if ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
}
