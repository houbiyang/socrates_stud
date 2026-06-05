<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue';

type ApiResponse<T> = {
  code: string;
  message: string;
  data: T;
};

type SessionState = {
  currentStage: string;
  sessionStatus: string;
  currentTurnNo: number;
  canAdvance: boolean;
  nextStage: string | null;
  latestSummary: string;
  lastActiveTime: string;
};

type SessionOperateResponse = {
  studySessionId: number;
  sessionNo: string;
  state: SessionState;
  message: string;
};

type ProviderSummary = {
  aiEnabled: boolean;
  currentProvider: string;
  diagnosisProvider: string;
  learningPlanProvider: string;
  discussionProvider: string;
  resourceProvider: string;
  resourceReviewProvider: string;
  exerciseProvider: string;
  reflectionProvider: string;
  fallbackFlags: Record<string, boolean>;
  fallbackReasons: Record<string, string>;
};

type DeterministicFacts = {
  diagnosisProvider: string;
  judgeMode: string;
  masteryMode: string;
};

type SessionDetail = SessionOperateResponse & {
  studentId: number;
  subjectName: string;
  moduleName: string;
  targetSummary: string;
  latestSummary: string;
  diagnosisReport?: Record<string, unknown>;
  learningPlan?: Record<string, unknown>;
  discussionTurns?: Array<Record<string, unknown>>;
  providerSummary?: ProviderSummary;
  fallbackStages?: string[];
  lastAiErrorSummary?: string;
  deterministicFacts?: DeterministicFacts;
};

type DiagnosisQuestion = {
  questionCode: string;
  questionText: string;
  focusAbility: string;
  options: Array<{ optionCode: string; optionText: string }>;
};

type DiagnosisQuestionSet = {
  studySessionId: number;
  targetKnowledgePointId: number;
  targetKnowledgePointName: string;
  questions: DiagnosisQuestion[];
};

type DiagnosisResult = {
  studySessionId: number;
  targetKnowledgePointId: number;
  mastery: number;
  confidence: number;
  prerequisiteGaps: string[];
  misconceptionTags: string[];
  needDiscussion: boolean;
  summary: string;
};

type LearningPlan = {
  sessionId: number;
  targetKnowledgePointId: number;
  sessionGoal: string;
  pathType: string;
  prerequisiteRepairItems: string[];
  discussionFocus: string[];
  resourceRequirements: string[];
  exercisePlan: {
    itemCount: number;
    difficultyLevel: string;
    practiceGoal: string;
  };
  needDiscussion: boolean;
  estimatedMinutes: number;
  planningReason: string;
};

type DiscussionMessage = {
  discussionFocus: string;
  roundNo: number;
  speakerAgent: string;
  messageType: string;
  argumentTitle: string;
  argumentContent: string;
  evidence: string;
  misconceptionTarget: string;
  synthesisConclusion: string;
  nextAction: string;
};

type DiscussionResult = {
  messages: DiscussionMessage[];
  synthesisConclusion?: string;
};

type ResourceBundle = {
  title: string;
  explanation: string;
  conceptMap: string;
  misconceptionCorrection: string;
  discussionSummary: string;
  resourceType: string;
  difficultyLevel: string;
  reviewStatus: string;
  retryCount: number;
};

type ExerciseItem = {
  exerciseItemId: number;
  questionStem: string;
  options: Array<{ optionCode: string; optionText: string }>;
  correctAnswer: string;
  explanation: string;
  misconceptionTarget: string;
};

type ExerciseRecord = {
  exerciseRecordId: number;
  exerciseItemId: number;
  submittedAnswer: string;
  correctAnswer: string;
  correct: boolean;
  score: number;
  feedback: string;
};

type ReflectionReport = {
  masteryBefore: number;
  masteryAfter: number;
  exerciseAccuracy: number;
  learningSummary: string;
  reflectionQuestions: string[];
  nextStepSuggestion: string;
};

type SseEvent = {
  id: number;
  eventName: string;
  message: string;
  stage?: string;
  time: string;
};

const apiBase = '/api';
const healthStatus = ref('未检查');
const healthService = ref('');
const loading = ref(false);
const errorMessage = ref('');
const sessionId = ref<number | null>(null);
const sessionNo = ref('');
const sessionState = ref<SessionState | null>(null);
const sessionDetail = ref<SessionDetail | null>(null);
const diagnosisQuestionSet = ref<DiagnosisQuestionSet | null>(null);
const diagnosisResult = ref<DiagnosisResult | null>(null);
const learningPlan = ref<LearningPlan | null>(null);
const discussionResult = ref<DiscussionResult | null>(null);
const resourceBundle = ref<ResourceBundle | null>(null);
const exerciseItems = ref<ExerciseItem[]>([]);
const exerciseRecords = ref<ExerciseRecord[]>([]);
const reflectionReport = ref<ReflectionReport | null>(null);
const diagnosisAnswers = ref<Record<string, string>>({});
const exerciseAnswers = ref<Record<number, string>>({});
const sseConnected = ref(false);
const sseEvents = ref<SseEvent[]>([]);
const eventSource = ref<EventSource | null>(null);

const flowSteps = [
  { key: 'DIAGNOSING', label: '诊断' },
  { key: 'PLANNING', label: '规划' },
  { key: 'DISCUSSING', label: '深度讨论' },
  { key: 'PRACTICING', label: '资源与练习' },
  { key: 'REFLECTION', label: '反思' },
  { key: 'COMPLETED', label: '完成' }
];

const currentStage = computed(() => sessionState.value?.currentStage ?? '未创建');
const isCompleted = computed(() => sessionState.value?.currentStage === 'COMPLETED');
const targetKnowledgePoint = computed(() =>
  diagnosisQuestionSet.value?.targetKnowledgePointName
    ?? learningPlan.value?.targetKnowledgePointId
    ?? '牛顿第二定律'
);
const latestEvent = computed(() => sseEvents.value[0]);
const providerSummary = computed(() => sessionDetail.value?.providerSummary);
const deterministicFacts = computed<DeterministicFacts>(() => sessionDetail.value?.deterministicFacts ?? {
  diagnosisProvider: 'RULE_BASED',
  judgeMode: 'DETERMINISTIC',
  masteryMode: 'DETERMINISTIC'
});
const fallbackStages = computed(() => sessionDetail.value?.fallbackStages ?? []);
const lastFallbackReason = computed(() =>
  sessionDetail.value?.lastAiErrorSummary
    || resolveLastFallbackReason()
    || '暂无 fallback'
);
const providerRows = computed(() => {
  const summary = providerSummary.value;
  const fallbackFlags = summary?.fallbackFlags ?? {};
  const fallbackReasons = summary?.fallbackReasons ?? {};
  return [
    buildProviderRow('diagnosis', '诊断', summary?.diagnosisProvider ?? 'RULE_BASED', false, ''),
    buildProviderRow('learningPlan', '学习规划', summary?.learningPlanProvider ?? '未执行', fallbackFlags.learningPlan, fallbackReasons.learningPlan),
    buildProviderRow('discussion', '深度讨论', summary?.discussionProvider ?? '未执行', fallbackFlags.discussion, fallbackReasons.discussion),
    buildProviderRow('resource', '资源生成', summary?.resourceProvider ?? '未执行', fallbackFlags.resource, fallbackReasons.resource),
    buildProviderRow('resourceReview', '资源审核', summary?.resourceReviewProvider ?? '未执行', fallbackFlags.resourceReview, fallbackReasons.resourceReview),
    buildProviderRow('exercise', '练习生成', summary?.exerciseProvider ?? '未执行', fallbackFlags.exercise, fallbackReasons.exercise),
    buildProviderRow('reflection', '反思生成', summary?.reflectionProvider ?? '未执行', fallbackFlags.reflection, fallbackReasons.reflection)
  ];
});
const latestAiProviderEvidence = computed(() => {
  const aiRow = providerRows.value.find((row) => row.provider.startsWith('AI:'));
  if (aiRow) {
    return `${aiRow.label} 使用 ${aiRow.provider}`;
  }
  return providerSummary.value?.aiEnabled
    ? 'AI 已开启，但当前详情中暂无 AI 成功记录'
    : 'AI_ENABLED=false，当前默认规则化链路';
});
const latestFallbackEvidence = computed(() => {
  if (fallbackStages.value.length === 0) {
    return '暂无 fallback 记录';
  }
  return `${fallbackStages.value.map(resolveStageLabel).join('、')} 已回退；原因：${lastFallbackReason.value}`;
});
const redisSummary = computed(() => {
  const state = sessionState.value;
  if (!state) {
    return ['等待创建会话'];
  }
  return [
    `currentStage=${state.currentStage}`,
    `sessionStatus=${state.sessionStatus}`,
    `nextStage=${state.nextStage ?? ''}`,
    `latestSummary=${state.latestSummary}`
  ];
});

function buildProviderRow(
  key: string,
  label: string,
  provider: string,
  fallback?: boolean,
  fallbackReason?: string
) {
  return {
    key,
    label,
    provider,
    fallback: Boolean(fallback),
    fallbackReason: fallbackReason ?? ''
  };
}

function resolveStageLabel(stage: string) {
  const labels: Record<string, string> = {
    learningPlan: '学习规划',
    discussion: '深度讨论',
    resource: '资源生成',
    resourceReview: '资源审核',
    exercise: '练习生成',
    reflection: '反思生成'
  };
  return labels[stage] ?? stage;
}

function resolveLastFallbackReason() {
  const reasons = Object.values(providerSummary.value?.fallbackReasons ?? {}).filter(Boolean);
  return reasons.length === 0 ? '' : reasons[reasons.length - 1];
}

function canQueryExerciseItems() {
  return Boolean(resourceBundle.value)
    || currentStage.value === 'PRACTICING'
    || currentStage.value === 'COMPLETED';
}

async function requestApi<T>(path: string, options: RequestInit = {}): Promise<T> {
  const response = await fetch(`${apiBase}${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers ?? {})
    },
    ...options
  });
  if (!response.ok) {
    throw new Error(`接口请求失败：${response.status}`);
  }
  const body = await response.json() as ApiResponse<T>;
  if (body.code !== '200') {
    throw new Error(body.message || '接口返回失败');
  }
  return body.data;
}

async function runAction(action: () => Promise<void>) {
  loading.value = true;
  errorMessage.value = '';
  try {
    await action();
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '未知错误';
  } finally {
    loading.value = false;
  }
}

async function checkHealth() {
  await runAction(async () => {
    const data = await requestApi<{ status: string; service: string }>('/health');
    healthStatus.value = data.status;
    healthService.value = data.service;
  });
}

async function createSession() {
  await runAction(async () => {
    resetSessionData();
    const data = await requestApi<SessionOperateResponse>('/sessions', {
      method: 'POST',
      body: JSON.stringify({})
    });
    applyOperateResponse(data);
    connectSse(data.studySessionId);
    await loadDiagnosisQuestions();
  });
}

async function advanceSession() {
  if (!sessionId.value) {
    errorMessage.value = '请先创建会话';
    return;
  }
  await runAction(async () => {
    const data = await requestApi<SessionOperateResponse>(`/sessions/${sessionId.value}/advance`, {
      method: 'POST'
    });
    applyOperateResponse(data);
    await refreshAll();
  });
}

async function refreshSessionDetail() {
  if (!sessionId.value) {
    return;
  }
  const data = await requestApi<SessionDetail>(`/sessions/${sessionId.value}`);
  sessionDetail.value = data;
  sessionState.value = data.state;
  sessionNo.value = data.sessionNo;
}

async function loadDiagnosisQuestions() {
  if (!sessionId.value) {
    return;
  }
  diagnosisQuestionSet.value = await requestApi<DiagnosisQuestionSet>(`/sessions/${sessionId.value}/diagnosis/questions`);
  const nextAnswers: Record<string, string> = {};
  for (const question of diagnosisQuestionSet.value.questions) {
    nextAnswers[question.questionCode] = resolveDemoDiagnosisAnswer(question.questionCode);
  }
  diagnosisAnswers.value = nextAnswers;
}

async function submitDiagnosisAnswers() {
  if (!sessionId.value || !diagnosisQuestionSet.value) {
    errorMessage.value = '请先创建会话并获取诊断题';
    return;
  }
  await runAction(async () => {
    diagnosisResult.value = await requestApi<DiagnosisResult>(`/sessions/${sessionId.value}/diagnosis/answers`, {
      method: 'POST',
      body: JSON.stringify({
        targetKnowledgePointId: diagnosisQuestionSet.value?.targetKnowledgePointId ?? 1,
        answers: Object.entries(diagnosisAnswers.value).map(([questionCode, selectedOptionCode]) => ({
          questionCode,
          selectedOptionCode
        }))
      })
    });
    await refreshAll();
  });
}

async function submitExerciseAnswers() {
  if (!sessionId.value || exerciseItems.value.length === 0) {
    errorMessage.value = '请先生成并查询练习题';
    return;
  }
  await runAction(async () => {
    exerciseRecords.value = await requestApi<ExerciseRecord[]>(`/sessions/${sessionId.value}/practice/answers`, {
      method: 'POST',
      body: JSON.stringify({
        answerDurationSeconds: 60,
        answers: exerciseItems.value.map((item) => ({
          exerciseItemId: item.exerciseItemId,
          submittedAnswer: exerciseAnswers.value[item.exerciseItemId] || item.correctAnswer
        }))
      })
    });
    await refreshAll();
  });
}

async function refreshAll() {
  if (!sessionId.value) {
    return;
  }
  await refreshSessionDetail();
  await Promise.allSettled([
    loadOptional(`/sessions/${sessionId.value}/diagnosis/result`, diagnosisResult),
    loadOptional(`/sessions/${sessionId.value}/learning-plan`, learningPlan),
    loadOptional(`/sessions/${sessionId.value}/discussion`, discussionResult),
    loadOptional(`/sessions/${sessionId.value}/resources`, resourceBundle),
    loadOptional(`/sessions/${sessionId.value}/practice/records`, exerciseRecords),
    loadOptional(`/sessions/${sessionId.value}/practice/reflection`, reflectionReport)
  ]);
  if (canQueryExerciseItems()) {
    await loadOptional(`/sessions/${sessionId.value}/practice/exercises`, exerciseItems);
  }
  for (const item of exerciseItems.value) {
    exerciseAnswers.value[item.exerciseItemId] = exerciseAnswers.value[item.exerciseItemId] || item.correctAnswer;
  }
}

async function loadOptional<T>(path: string, target: { value: T }) {
  try {
    const data = await requestApi<T>(path);
    if (data !== null && data !== undefined) {
      target.value = data;
    }
  } catch {
    // 演示页允许阶段未到达时暂不展示该卡片。
  }
}

function connectSse(nextSessionId: number) {
  eventSource.value?.close();
  sseEvents.value = [];
  const source = new EventSource(`${apiBase}/sessions/${nextSessionId}/events`);
  eventSource.value = source;
  sseConnected.value = true;
  const eventNames = [
    'connected',
    'session-state-snapshot',
    'session-stage-changed',
    'diagnosis-questions-ready',
    'diagnosis-result-generated',
    'discussion-turn-generated',
    'resource-generated',
    'resource-reviewed',
    'exercise-generated',
    'exercise-answer-submitted',
    'mastery-updated',
    'reflection-completed',
    'session-completed'
  ];
  for (const eventName of eventNames) {
    source.addEventListener(eventName, (event) => appendSseEvent(eventName, event as MessageEvent<string>));
  }
  source.onerror = () => {
    sseConnected.value = false;
  };
}

function appendSseEvent(eventName: string, event: MessageEvent<string>) {
  const parsed = parseEventData(event.data);
  sseEvents.value.unshift({
    id: Date.now() + Math.random(),
    eventName,
    message: parsed.message ?? event.data,
    stage: parsed.currentStage,
    time: parsed.eventTime ?? new Date().toLocaleTimeString()
  });
  sseEvents.value = sseEvents.value.slice(0, 80);
}

function parseEventData(data: string): Record<string, string> {
  try {
    return JSON.parse(data) as Record<string, string>;
  } catch {
    return { message: data };
  }
}

function applyOperateResponse(data: SessionOperateResponse) {
  sessionId.value = data.studySessionId;
  sessionNo.value = data.sessionNo;
  sessionState.value = data.state;
}

function resetSessionData() {
  eventSource.value?.close();
  sessionId.value = null;
  sessionNo.value = '';
  sessionState.value = null;
  sessionDetail.value = null;
  diagnosisQuestionSet.value = null;
  diagnosisResult.value = null;
  learningPlan.value = null;
  discussionResult.value = null;
  resourceBundle.value = null;
  exerciseItems.value = [];
  exerciseRecords.value = [];
  reflectionReport.value = null;
  diagnosisAnswers.value = {};
  exerciseAnswers.value = {};
  sseEvents.value = [];
  sseConnected.value = false;
}

function resolveDemoDiagnosisAnswer(questionCode: string) {
  const answers: Record<string, string> = {
    'N2L-001': 'B',
    'N2L-002': 'A',
    'N2L-003': 'A'
  };
  return answers[questionCode] ?? '';
}

function parseJson<T>(value: unknown, fallback: T): T {
  if (typeof value !== 'string') {
    return fallback;
  }
  try {
    return JSON.parse(value) as T;
  } catch {
    return fallback;
  }
}

const planFromDetail = computed(() => parseJson<LearningPlan>(
  sessionDetail.value?.learningPlan?.recommendedSteps,
  learningPlan.value as LearningPlan
));

onBeforeUnmount(() => {
  eventSource.value?.close();
});

checkHealth();
</script>

<template>
  <main class="dashboard-shell">
    <section class="hero-panel">
      <div>
        <p class="eyebrow">智学伴 × 苏格拉底 · 高中物理力学基础</p>
        <h1>学习会话演示控制台</h1>
        <p class="hero-copy">第一屏直接演示完整闭环：诊断、规划、深度讨论、资源、练习、反思与完成态。</p>
      </div>
      <div class="status-grid">
        <div class="metric-card">
          <span>Session ID</span>
          <strong>{{ sessionId ?? '未创建' }}</strong>
        </div>
        <div class="metric-card">
          <span>当前阶段</span>
          <strong>{{ currentStage }}</strong>
        </div>
        <div class="metric-card">
          <span>目标知识点</span>
          <strong>{{ targetKnowledgePoint }}</strong>
        </div>
        <div class="metric-card">
          <span>健康检查</span>
          <strong>{{ healthStatus }}</strong>
          <small>{{ healthService }}</small>
        </div>
        <div class="metric-card finish">
          <span>完成状态</span>
          <strong>{{ isCompleted ? '已完成' : '进行中' }}</strong>
        </div>
      </div>
    </section>

    <p v-if="errorMessage" class="error-banner">{{ errorMessage }}</p>

    <section class="workspace-grid">
      <aside class="flow-panel">
        <h2>学习闭环</h2>
        <div class="flow-list">
          <div
            v-for="step in flowSteps"
            :key="step.key"
            class="flow-step"
            :class="{ active: currentStage === step.key, done: currentStage === 'COMPLETED' }"
          >
            <span class="flow-dot"></span>
            <div>
              <strong>{{ step.label }}</strong>
              <small>{{ step.key }}</small>
            </div>
          </div>
        </div>
        <div class="session-note">
          <strong>会话编号</strong>
          <span>{{ sessionNo || '暂无' }}</span>
        </div>
      </aside>

      <section class="content-panel">
        <div class="section-heading">
          <div>
            <p class="eyebrow">主内容区</p>
            <h2>{{ sessionState?.latestSummary || '等待创建学习会话' }}</h2>
          </div>
          <button class="ghost-button" type="button" :disabled="!sessionId || loading" @click="runAction(refreshAll)">
            刷新全部数据
          </button>
        </div>

        <div class="card-grid">
          <article class="info-card wide ai-observe-card">
            <div class="section-heading compact">
              <div>
                <p class="eyebrow">AI 灰度观测区</p>
                <h3>Provider 使用与确定性事实</h3>
              </div>
              <span class="provider-badge" :class="providerSummary?.aiEnabled ? 'ai' : 'rule'">
                AI_ENABLED={{ providerSummary?.aiEnabled ? 'true' : 'false' }}
              </span>
            </div>

            <div class="ai-summary-grid">
              <div class="ai-summary-item">
                <span>当前供应商</span>
                <strong>{{ providerSummary?.currentProvider || 'none' }}</strong>
              </div>
              <div class="ai-summary-item warning">
                <span>fallback 阶段</span>
                <strong>{{ fallbackStages.length ? fallbackStages.map(resolveStageLabel).join('、') : '无' }}</strong>
              </div>
              <div class="ai-summary-item">
                <span>最近 fallback 原因</span>
                <strong>{{ lastFallbackReason }}</strong>
              </div>
            </div>

            <div class="deterministic-strip">
              <span>DiagnosisProvider={{ deterministicFacts.diagnosisProvider }}</span>
              <span>判题={{ deterministicFacts.judgeMode }}</span>
              <span>掌握度计算={{ deterministicFacts.masteryMode }}</span>
            </div>

            <div class="provider-table">
              <div v-for="row in providerRows" :key="row.key" class="provider-row">
                <strong>{{ row.label }}</strong>
                <span class="provider-badge" :class="row.provider.startsWith('AI:') ? 'ai' : row.provider === '未执行' ? 'pending' : 'rule'">
                  {{ row.provider }}
                </span>
                <span class="fallback-badge" :class="{ active: row.fallback }">
                  {{ row.fallback ? 'fallback' : 'no fallback' }}
                </span>
                <small>{{ row.fallbackReason || '无回退原因' }}</small>
              </div>
            </div>
          </article>

          <article class="info-card wide">
            <h3>诊断题与答案提交</h3>
            <div v-if="diagnosisQuestionSet" class="question-list">
              <div v-for="question in diagnosisQuestionSet.questions" :key="question.questionCode" class="question-item">
                <strong>{{ question.questionCode }} · {{ question.focusAbility }}</strong>
                <p>{{ question.questionText }}</p>
                <div class="option-row">
                  <label v-for="option in question.options" :key="option.optionCode">
                    <input v-model="diagnosisAnswers[question.questionCode]" type="radio" :value="option.optionCode" />
                    {{ option.optionCode }}. {{ option.optionText }}
                  </label>
                </div>
              </div>
            </div>
            <p v-else class="muted">创建会话后自动加载诊断题。</p>
          </article>

          <article class="info-card">
            <h3>诊断结果</h3>
            <template v-if="diagnosisResult">
              <p>掌握度：<strong>{{ diagnosisResult.mastery }}</strong>，置信度：{{ diagnosisResult.confidence }}</p>
              <p>是否进入讨论：{{ diagnosisResult.needDiscussion ? '是' : '否' }}</p>
              <div class="tag-list">
                <span v-for="tag in diagnosisResult.misconceptionTags" :key="tag">{{ tag }}</span>
              </div>
              <p class="muted">{{ diagnosisResult.summary }}</p>
            </template>
            <p v-else class="muted">提交诊断答案后展示结构化诊断。</p>
          </article>

          <article class="info-card">
            <h3>学习规划</h3>
            <template v-if="learningPlan || planFromDetail">
              <p>{{ (learningPlan || planFromDetail)?.sessionGoal }}</p>
              <p>路径：<strong>{{ (learningPlan || planFromDetail)?.pathType }}</strong></p>
              <p>预计：{{ (learningPlan || planFromDetail)?.estimatedMinutes }} 分钟</p>
              <div class="tag-list">
                <span v-for="focus in (learningPlan || planFromDetail)?.discussionFocus" :key="focus">{{ focus }}</span>
              </div>
            </template>
            <p v-else class="muted">推进到规划阶段后展示。</p>
          </article>

          <article class="info-card wide">
            <h3>深度讨论轮次</h3>
            <div v-if="discussionResult?.messages?.length" class="discussion-list">
              <div v-for="message in discussionResult.messages" :key="`${message.roundNo}-${message.speakerAgent}-${message.argumentTitle}`" class="discussion-item">
                <span>{{ message.speakerAgent }} · 第 {{ message.roundNo }} 轮 · {{ message.messageType }}</span>
                <strong>{{ message.argumentTitle }}</strong>
                <p>{{ message.argumentContent }}</p>
                <small>{{ message.evidence }}</small>
              </div>
            </div>
            <p v-else class="muted">推进到讨论完成后展示 2 轮结构化讨论。</p>
          </article>

          <article class="info-card">
            <h3>资源包</h3>
            <template v-if="resourceBundle">
              <p><strong>{{ resourceBundle.title }}</strong></p>
              <p>{{ resourceBundle.explanation }}</p>
              <p>类型：{{ resourceBundle.resourceType }} · 难度：{{ resourceBundle.difficultyLevel }}</p>
              <p>审核：{{ resourceBundle.reviewStatus }}，返工次数：{{ resourceBundle.retryCount }}</p>
            </template>
            <p v-else class="muted">推进到资源生成后展示。</p>
          </article>

          <article class="info-card">
            <h3>Redis / 后端状态摘要</h3>
            <ul class="plain-list">
              <li v-for="item in redisSummary" :key="item">{{ item }}</li>
            </ul>
          </article>

          <article class="info-card wide">
            <h3>练习题与提交</h3>
            <div v-if="exerciseItems.length" class="question-list">
              <div v-for="item in exerciseItems" :key="item.exerciseItemId" class="question-item">
                <strong>#{{ item.exerciseItemId }} · {{ item.misconceptionTarget }}</strong>
                <p>{{ item.questionStem }}</p>
                <div class="option-row">
                  <label v-for="option in item.options" :key="option.optionCode">
                    <input v-model="exerciseAnswers[item.exerciseItemId]" type="radio" :value="option.optionCode" />
                    {{ option.optionCode }}. {{ option.optionText }}
                  </label>
                </div>
                <small>{{ item.explanation }}</small>
              </div>
            </div>
            <p v-else class="muted">推进到 PRACTICING 后展示练习题。</p>
          </article>

          <article class="info-card">
            <h3>判题记录</h3>
            <div v-if="exerciseRecords.length" class="record-list">
              <div v-for="record in exerciseRecords" :key="record.exerciseRecordId">
                <strong>#{{ record.exerciseRecordId }} {{ record.correct ? '正确' : '错误' }}</strong>
                <span>提交：{{ record.submittedAnswer }} / 正解：{{ record.correctAnswer }}</span>
                <small>{{ record.feedback }}</small>
              </div>
            </div>
            <p v-else class="muted">提交练习后展示。</p>
          </article>

          <article class="info-card">
            <h3>反思报告</h3>
            <template v-if="reflectionReport">
              <p>掌握度：{{ reflectionReport.masteryBefore }} -> <strong>{{ reflectionReport.masteryAfter }}</strong></p>
              <p>正确率：{{ reflectionReport.exerciseAccuracy }}</p>
              <p>{{ reflectionReport.learningSummary }}</p>
              <ul class="plain-list">
                <li v-for="question in reflectionReport.reflectionQuestions" :key="question">{{ question }}</li>
              </ul>
              <p class="muted">{{ reflectionReport.nextStepSuggestion }}</p>
            </template>
            <p v-else class="muted">提交练习答案后生成最终反思。</p>
          </article>
        </div>
      </section>

      <aside class="event-panel">
        <div class="section-heading compact">
          <div>
            <p class="eyebrow">SSE 事件流</p>
            <h2>{{ sseConnected ? '已连接' : '未连接' }}</h2>
          </div>
          <span class="live-dot" :class="{ online: sseConnected }"></span>
        </div>
        <div class="latest-event">
          <strong>最近阶段变更</strong>
          <span>{{ latestEvent?.eventName || '暂无事件' }}</span>
          <small>{{ latestEvent?.message }}</small>
        </div>
        <div class="latest-event ai-evidence">
          <strong>AI / fallback 证据</strong>
          <span>{{ latestAiProviderEvidence }}</span>
          <small>{{ latestFallbackEvidence }}</small>
        </div>
        <div class="event-list">
          <div v-for="event in sseEvents" :key="event.id" class="event-item">
            <span>{{ event.eventName }}</span>
            <strong>{{ event.stage || '-' }}</strong>
            <p>{{ event.message }}</p>
            <small>{{ event.time }}</small>
          </div>
        </div>
      </aside>
    </section>

    <section class="action-bar">
      <button type="button" :disabled="loading" @click="createSession">创建会话</button>
      <button type="button" :disabled="loading || !sessionId" @click="advanceSession">推进下一阶段</button>
      <button type="button" :disabled="loading || !sessionId" @click="runAction(refreshSessionDetail)">刷新会话详情</button>
      <button type="button" :disabled="loading || !sessionId" @click="submitDiagnosisAnswers">提交诊断答案</button>
      <button type="button" :disabled="loading || !sessionId || exerciseItems.length === 0" @click="submitExerciseAnswers">提交练习答案</button>
    </section>
  </main>
</template>
