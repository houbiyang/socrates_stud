package com.zhixueban.socrates.session.practice.controller;

import com.zhixueban.socrates.common.ApiResponse;
import com.zhixueban.socrates.session.practice.model.dto.ExerciseAnswerSubmitRequest;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;
import com.zhixueban.socrates.session.practice.service.PracticeFlowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 练习与反思控制器。
 *
 * @author Codex
 * @since 0.0.1
 */
@RestController
@RequestMapping("/sessions/{studySessionId}/practice")
public class PracticeController {

    /**
     * 练习与反思流程服务。
     */
    private final PracticeFlowService practiceFlowService;

    public PracticeController(PracticeFlowService practiceFlowService) {
        this.practiceFlowService = practiceFlowService;
    }

    /**
     * 查询练习题。
     *
     * @param studySessionId 学习会话主键
     * @return 练习题列表
     */
    @GetMapping("/exercises")
    public ApiResponse<List<StructuredExerciseItemResponse>> getExerciseItems(@PathVariable Long studySessionId) {
        return ApiResponse.success(practiceFlowService.getExerciseItems(studySessionId));
    }

    /**
     * 生成练习题。
     *
     * @param studySessionId 学习会话主键
     * @return 练习题列表
     */
    @PostMapping("/exercises/generate")
    public ApiResponse<List<StructuredExerciseItemResponse>> generateExerciseItems(@PathVariable Long studySessionId) {
        return ApiResponse.success(practiceFlowService.generateExerciseItems(studySessionId));
    }

    /**
     * 提交练习答案。
     *
     * @param studySessionId 学习会话主键
     * @param request 提交请求
     * @return 练习记录列表
     */
    @PostMapping("/answers")
    public ApiResponse<List<StructuredExerciseRecordResponse>> submitAnswers(@PathVariable Long studySessionId,
                                                                             @RequestBody ExerciseAnswerSubmitRequest request) {
        return ApiResponse.success(practiceFlowService.submitAnswers(studySessionId, request));
    }

    /**
     * 查询练习记录。
     *
     * @param studySessionId 学习会话主键
     * @return 练习记录列表
     */
    @GetMapping("/records")
    public ApiResponse<List<StructuredExerciseRecordResponse>> getExerciseRecords(@PathVariable Long studySessionId) {
        return ApiResponse.success(practiceFlowService.getExerciseRecords(studySessionId));
    }

    /**
     * 查询反思报告。
     *
     * @param studySessionId 学习会话主键
     * @return 反思报告
     */
    @GetMapping("/reflection")
    public ApiResponse<StructuredReflectionReportResponse> getReflectionReport(@PathVariable Long studySessionId) {
        return ApiResponse.success(practiceFlowService.getReflectionReport(studySessionId));
    }
}
