package com.zhixueban.socrates.session.controller;

import com.zhixueban.socrates.common.ApiResponse;
import com.zhixueban.socrates.session.model.dto.LearningSessionCreateRequest;
import com.zhixueban.socrates.session.model.vo.LearningSessionDetailResponse;
import com.zhixueban.socrates.session.model.vo.LearningSessionOperateResponse;
import com.zhixueban.socrates.session.service.LearningSessionService;
import com.zhixueban.socrates.sse.SseEmitterManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * 学习会话控制器。
 *
 * @author Codex
 * @since 0.0.1
 */
@RestController
@RequestMapping("/sessions")
public class LearningSessionController {

    /**
     * UTF-8 编码的 SSE 响应类型。
     */
    private static final String UTF8_TEXT_EVENT_STREAM = "text/event-stream;charset=UTF-8";

    /**
     * 学习会话服务。
     */
    private final LearningSessionService learningSessionService;

    /**
     * SSE 连接管理器。
     */
    private final SseEmitterManager sseEmitterManager;

    public LearningSessionController(LearningSessionService learningSessionService,
                                     SseEmitterManager sseEmitterManager) {
        this.learningSessionService = learningSessionService;
        this.sseEmitterManager = sseEmitterManager;
    }

    /**
     * 创建学习会话。
     *
     * @param request 创建请求
     * @return 创建结果
     */
    @PostMapping
    public ApiResponse<LearningSessionOperateResponse> createSession(@RequestBody LearningSessionCreateRequest request) {
        return ApiResponse.success(learningSessionService.createSession(request));
    }

    /**
     * 查询学习会话详情。
     *
     * @param studySessionId 学习会话主键
     * @return 会话详情
     */
    @GetMapping("/{studySessionId}")
    public ApiResponse<LearningSessionDetailResponse> getSessionDetail(@PathVariable Long studySessionId) {
        return ApiResponse.success(learningSessionService.getSessionDetail(studySessionId));
    }

    /**
     * 推进学习会话到下一阶段。
     *
     * @param studySessionId 学习会话主键
     * @return 推进结果
     */
    @PostMapping("/{studySessionId}/advance")
    public ApiResponse<LearningSessionOperateResponse> advanceSession(@PathVariable Long studySessionId) {
        return ApiResponse.success(learningSessionService.advanceSession(studySessionId));
    }

    /**
     * 订阅学习会话阶段事件。
     *
     * @param studySessionId 学习会话主键
     * @return SSE 发射器
     * @throws IOException 发送异常
     */
    @GetMapping(value = "/{studySessionId}/events", produces = UTF8_TEXT_EVENT_STREAM)
    public SseEmitter subscribeSessionEvents(@PathVariable Long studySessionId) throws IOException {
        SseEmitter emitter = sseEmitterManager.connect(String.valueOf(studySessionId));
        sseEmitterManager.send(String.valueOf(studySessionId), "connected", "学习会话事件订阅已建立");
        LearningSessionDetailResponse detailResponse = learningSessionService.getSessionDetail(studySessionId);
        sseEmitterManager.send(String.valueOf(studySessionId), "session-state-snapshot", detailResponse.getState());
        return emitter;
    }
}
