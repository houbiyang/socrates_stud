package com.zhixueban.socrates.ai;

import com.zhixueban.socrates.ai.model.AiChatRequest;

/**
 * AI 对话客户端。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface AiChatClient {

    /**
     * 执行对话补全。
     *
     * @param request 对话请求
     * @return 模型输出文本
     */
    String chat(AiChatRequest request);
}
