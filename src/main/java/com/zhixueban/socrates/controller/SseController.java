package com.zhixueban.socrates.controller;

import com.zhixueban.socrates.sse.SseEmitterManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * SSE 基础连接控制器。
 *
 * @author Codex
 * @since 0.0.1
 */
@RestController
@RequestMapping("/sse")
public class SseController {

    /**
     * UTF-8 编码的 SSE 响应类型。
     */
    private static final String UTF8_TEXT_EVENT_STREAM = "text/event-stream;charset=UTF-8";

    /**
     * SSE 连接管理器。
     */
    private final SseEmitterManager sseEmitterManager;

    public SseController(SseEmitterManager sseEmitterManager) {
        this.sseEmitterManager = sseEmitterManager;
    }

    /**
     * 建立 SSE 连接并立即返回一条初始化事件。
     *
     * @param sessionId 会话编号
     * @return SSE 发射器
     * @throws IOException 发送异常
     */
    @GetMapping(value = "/connect/{sessionId}", produces = UTF8_TEXT_EVENT_STREAM)
    public SseEmitter connect(@PathVariable String sessionId) throws IOException {
        SseEmitter emitter = sseEmitterManager.connect(sessionId);
        sseEmitterManager.send(sessionId, "connected", "SSE 连接已建立");
        return emitter;
    }
}
