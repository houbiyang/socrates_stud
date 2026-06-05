package com.zhixueban.socrates.session.diagnosis.controller;

import com.zhixueban.socrates.common.ApiResponse;
import com.zhixueban.socrates.session.diagnosis.model.dto.DiagnosisAnswerSubmitRequest;
import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisQuestionSetResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.diagnosis.service.DiagnosisFlowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 诊断控制器。
 *
 * @author Codex
 * @since 0.0.1
 */
@RestController
@RequestMapping("/sessions/{studySessionId}/diagnosis")
public class DiagnosisController {

    /**
     * 诊断流程服务。
     */
    private final DiagnosisFlowService diagnosisFlowService;

    public DiagnosisController(DiagnosisFlowService diagnosisFlowService) {
        this.diagnosisFlowService = diagnosisFlowService;
    }

    /**
     * 获取诊断题。
     *
     * @param studySessionId 学习会话主键
     * @return 诊断题集合
     */
    @GetMapping("/questions")
    public ApiResponse<DiagnosisQuestionSetResponse> getQuestions(@PathVariable Long studySessionId) {
        return ApiResponse.success(diagnosisFlowService.getQuestions(studySessionId));
    }

    /**
     * 提交诊断答案。
     *
     * @param studySessionId 学习会话主键
     * @param request 提交请求
     * @return 结构化诊断结果
     */
    @PostMapping("/answers")
    public ApiResponse<StructuredDiagnosisResultResponse> submitAnswers(@PathVariable Long studySessionId,
                                                                        @RequestBody DiagnosisAnswerSubmitRequest request) {
        return ApiResponse.success(diagnosisFlowService.submitAnswers(studySessionId, request));
    }

    /**
     * 查询诊断结果。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化诊断结果
     */
    @GetMapping("/result")
    public ApiResponse<StructuredDiagnosisResultResponse> getResult(@PathVariable Long studySessionId) {
        return ApiResponse.success(diagnosisFlowService.getResult(studySessionId));
    }
}
