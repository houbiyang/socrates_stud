package com.zhixueban.socrates.session.orchestrator;

import com.zhixueban.socrates.session.agent.model.dto.AgentExecutionResult;
import com.zhixueban.socrates.session.orchestrator.model.LearningSessionRuntimeContext;

/**
 * 学习会话 Agent 协调器。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface AgentOrchestrator {

    /**
     * 驱动当前会话推进到下一阶段。
     *
     * @param runtimeContext 会话运行时上下文
     * @return 执行结果
     */
    AgentExecutionResult advance(LearningSessionRuntimeContext runtimeContext);
}
