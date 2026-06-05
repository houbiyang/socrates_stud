package com.zhixueban.socrates.ai.util;

/**
 * AI JSON 内容提取工具。
 *
 * <p>真实模型经常会把 JSON 包在 Markdown 代码块或解释文本中。本工具只负责从回复中提取第一个完整
 * JSON 对象或数组，字段结构仍交给各业务 Provider 校验。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public final class AiJsonContentExtractor {

    private AiJsonContentExtractor() {
    }

    /**
     * 提取 JSON 对象。
     *
     * @param content 模型回复内容
     * @param errorMessage 提取失败时的错误信息
     * @return JSON 对象文本
     */
    public static String extractObject(String content,
                                       String errorMessage) {
        return extract(content, '{', '}', errorMessage);
    }

    /**
     * 提取 JSON 数组。
     *
     * @param content 模型回复内容
     * @param errorMessage 提取失败时的错误信息
     * @return JSON 数组文本
     */
    public static String extractArray(String content,
                                      String errorMessage) {
        return extract(content, '[', ']', errorMessage);
    }

    private static String extract(String content,
                                  char startChar,
                                  char endChar,
                                  String errorMessage) {
        String normalizedContent = normalize(content);
        int startIndex = normalizedContent.indexOf(startChar);
        if (startIndex < 0) {
            throw new IllegalStateException(errorMessage);
        }
        int endIndex = findJsonEnd(normalizedContent, startIndex, startChar, endChar);
        if (endIndex < 0) {
            throw new IllegalStateException(errorMessage);
        }
        return normalizedContent.substring(startIndex, endIndex + 1).trim();
    }

    private static String normalize(String content) {
        if (content == null) {
            return "";
        }
        return content
                .replace("\uFEFF", "")
                .replace("```json", "")
                .replace("```JSON", "")
                .replace("```", "")
                .trim();
    }

    private static int findJsonEnd(String content,
                                   int startIndex,
                                   char startChar,
                                   char endChar) {
        int depth = 0;
        boolean insideString = false;
        boolean escaping = false;
        for (int index = startIndex; index < content.length(); index++) {
            char currentChar = content.charAt(index);
            if (escaping) {
                escaping = false;
                continue;
            }
            if (currentChar == '\\' && insideString) {
                escaping = true;
                continue;
            }
            if (currentChar == '"') {
                insideString = !insideString;
                continue;
            }
            if (insideString) {
                continue;
            }
            if (currentChar == startChar) {
                depth++;
            } else if (currentChar == endChar) {
                depth--;
                if (depth == 0) {
                    return index;
                }
            }
        }
        return -1;
    }
}
