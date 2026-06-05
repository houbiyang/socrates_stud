package com.zhixueban.socrates.sse;

import com.zhixueban.socrates.config.SseProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE 连接管理器。
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class SseEmitterManager {

    /**
     * UTF-8 编码的纯文本类型。
     */
    private static final MediaType UTF8_TEXT_PLAIN = new MediaType("text", "plain", StandardCharsets.UTF_8);

    /**
     * 当前在线 SSE 连接。
     */
    private final Map<String, SseEmitter> emitterMap = new ConcurrentHashMap<>();

    /**
     * SSE 配置。
     */
    private final SseProperties sseProperties;

    public SseEmitterManager(SseProperties sseProperties) {
        this.sseProperties = sseProperties;
    }

    /**
     * 创建或替换 SSE 连接。
     *
     * @param sessionId 会话编号
     * @return SSE 发射器
     */
    public SseEmitter connect(String sessionId) {
        SseEmitter emitter = new SseEmitter(sseProperties.getDefaultTimeoutMillis());
        emitterMap.put(sessionId, emitter);
        emitter.onCompletion(() -> emitterMap.remove(sessionId));
        emitter.onTimeout(() -> emitterMap.remove(sessionId));
        emitter.onError(throwable -> emitterMap.remove(sessionId));
        return emitter;
    }

    /**
     * 发送事件消息。
     *
     * @param sessionId 会话编号
     * @param eventName 事件名称
     * @param data 事件数据
     * @throws IOException 发送异常
     */
    public void send(String sessionId, String eventName, Object data) throws IOException {
        SseEmitter emitter = emitterMap.get(sessionId);
        if (emitter == null) {
            return;
        }
        if (data instanceof String textData) {
            emitter.send(SseEmitter.event().name(eventName).data(textData, UTF8_TEXT_PLAIN));
            return;
        }
        emitter.send(SseEmitter.event().name(eventName).data(data));
    }

    /**
     * 结束指定连接。
     *
     * @param sessionId 会话编号
     */
    public void complete(String sessionId) {
        SseEmitter emitter = emitterMap.remove(sessionId);
        if (emitter != null) {
            emitter.complete();
        }
    }
}
