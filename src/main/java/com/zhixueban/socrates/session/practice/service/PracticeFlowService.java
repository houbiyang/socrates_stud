package com.zhixueban.socrates.session.practice.service;

import com.zhixueban.socrates.session.practice.model.dto.ExerciseAnswerSubmitRequest;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;

import java.util.List;

/**
 * 练习与反思流程服务。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface PracticeFlowService {

    /**
     * 查询练习题。
     *
     * @param studySessionId 学习会话主键
     * @return 练习题列表
     */
    List<StructuredExerciseItemResponse> getExerciseItems(Long studySessionId);

    /**
     * 根据前置链路生成练习题。
     *
     * @param studySessionId 学习会话主键
     * @return 练习题列表
     */
    List<StructuredExerciseItemResponse> generateExerciseItems(Long studySessionId);

    /**
     * 提交练习答案并生成反思。
     *
     * @param studySessionId 学习会话主键
     * @param request 提交请求
     * @return 练习记录列表
     */
    List<StructuredExerciseRecordResponse> submitAnswers(Long studySessionId, ExerciseAnswerSubmitRequest request);

    /**
     * 查询练习记录。
     *
     * @param studySessionId 学习会话主键
     * @return 练习记录列表
     */
    List<StructuredExerciseRecordResponse> getExerciseRecords(Long studySessionId);

    /**
     * 查询反思报告。
     *
     * @param studySessionId 学习会话主键
     * @return 反思报告，未提交练习时返回空
     */
    StructuredReflectionReportResponse getReflectionReport(Long studySessionId);
}
