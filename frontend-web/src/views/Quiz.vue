<template>
  <div class="quiz-page">
    <!-- 加载中 -->
    <div v-if="loading" class="loading-box">
      <div class="loading-card">
        <van-loading size="32px" color="#07c160" vertical />
        <div class="loading-text">正在加载题目...</div>
      </div>
    </div>

    <!-- 题目区 -->
    <template v-else-if="quizData">
      <!-- HUD 区 -->
      <div class="quiz-hud">
        <div class="hud-row">
          <button class="hud-back" @click="onBack">
            <span class="back-icon">‹</span>
            <span>返回</span>
          </button>
          <span class="hud-count">第 {{ currentIndex + 1 }} / {{ quizData.questions.length }} 题</span>
          <span class="hud-xp">+{{ currentCorrectCount }} 经验</span>
        </div>
        <div class="hud-progress-bar">
          <span :style="{ width: progressPercent + '%' }"></span>
        </div>
        <!-- 分题进度指示 -->
        <div class="quiz-dots">
          <span
            v-for="(f, i) in submittedFlags"
            :key="'d-' + i"
            :class="[
              'quiz-dot',
              f ? (correctFlags[i] ? 'dot-ok' : 'dot-bad') : (i === currentIndex ? 'dot-cur' : 'dot-empty')
            ]"
          ></span>
          <span
            v-if="submittedFlags.length < quizData.questions.length"
            v-for="n in (quizData.questions.length - submittedFlags.length)"
            :key="'e'+n"
            class="quiz-dot dot-empty"
          ></span>
        </div>
      </div>

      <!-- 题目卡片 -->
      <QuestionCard
        v-if="currentQuestion"
        ref="cardRef"
        :question="currentQuestion"
        :index="currentIndex"
        :submitted="submittedFlags[currentIndex]"
        :is-correct="correctFlags[currentIndex]"
        :has-next="hasNext"
        @submit="onSubmitAnswer"
        @next="goNext"
        @finish="goReport"
      />

      <!-- 底部操作 -->
      <div class="quiz-bottom">
        <button
          v-if="!submittedFlags[currentIndex]"
          class="btn btn-disabled"
          disabled
        >
          请先作答
        </button>
        <button
          v-else-if="hasNext"
          class="btn btn-primary btn-block"
          @click="goNext"
        >
          下一题 <span class="btn-arrow">›</span>
        </button>
        <button
          v-else
          class="btn btn-primary btn-block"
          @click="goReport"
        >
          完成闯关 <span class="btn-arrow">›</span>
        </button>
      </div>

      <!-- 完成提示 -->
      <div v-if="!hasNext && submittedFlags[currentIndex]" class="clear-card">
        <div class="clear-title">🎉 闯关完成！</div>
        <div class="clear-desc">答对 {{ currentCorrectCount }} / {{ quizData.questions.length }} 题</div>
      </div>
    </template>

    <!-- 无数据 -->
    <div v-else class="empty-box">
      <div class="empty-card">
        <div class="empty-icon">❓</div>
        <div class="empty-text">暂无题目数据</div>
        <button class="btn btn-primary" @click="$router.push('/')">返回首页</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showDialog, showToast } from 'vant'
import { useQuizStore } from '@/stores/quiz'
import { useUserStore } from '@/stores/user'
import type { AnswerRecord, QuizData, Question } from '@/api/types'
import QuestionCard from '@/components/QuestionCard.vue'

const router = useRouter()
const quizStore = useQuizStore()
const userStore = useUserStore()

const loading = ref(true)
const quizData = ref<QuizData | null>(null)
const currentIndex = ref(0)
// 各题是否已提交
const submittedFlags = ref<boolean[]>([])
// 各题是否正确
const correctFlags = ref<boolean[]>([])
// 作答记录
const answerRecords = ref<AnswerRecord[]>([])
// 题目开始时间
let questionStartTime = Date.now()

const cardRef = ref<InstanceType<typeof QuestionCard> | null>(null)

// 当前题目
const currentQuestion = computed<Question | null>(() => {
  if (!quizData.value) return null
  return quizData.value.questions[currentIndex.value] || null
})

// 是否还有下一题
const hasNext = computed(() => {
  if (!quizData.value) return false
  return currentIndex.value < quizData.value.questions.length - 1
})

// 进度百分比
const progressPercent = computed(() => {
  if (!quizData.value) return 0
  const total = quizData.value.questions.length
  const done = submittedFlags.value.filter(Boolean).length
  return Math.round((done / total) * 100)
})

// 当前答对数量（显示 XP）
const currentCorrectCount = computed(() => {
  return correctFlags.value.filter(Boolean).length
})

// 提交单题，即时判分
function onSubmitAnswer(selected: string[]) {
  const q = currentQuestion.value
  if (!q) return
  // 判分：忽略顺序比对，answer 与 selected 集合相等即正确
  const correct = arrayEqualIgnoreOrder(selected, q.answer)
  const duration_ms = Date.now() - questionStartTime
  submittedFlags.value[currentIndex.value] = true
  correctFlags.value[currentIndex.value] = correct
  answerRecords.value.push({
    question_id: q.id,
    selected_answers: selected,
    is_correct: correct,
    duration_ms
  })
  showToast(correct ? '回答正确' : '回答错误')
}

// 忽略顺序比对两个字符串数组是否相等
function arrayEqualIgnoreOrder(a: string[], b: string[]): boolean {
  if (a.length !== b.length) return false
  const sa = [...a].sort()
  const sb = [...b].sort()
  return sa.every((v, i) => v === sb[i])
}

// 下一题
function goNext() {
  if (currentIndex.value < (quizData.value?.questions.length || 0) - 1) {
    currentIndex.value += 1
    questionStartTime = Date.now()
    nextTick(() => {
      cardRef.value?.reset?.()
      window.scrollTo({ top: 0, behavior: 'smooth' })
    })
  }
}

// 查看报告
function goReport() {
  // 保存转场数据
  quizStore.setAnswers(answerRecords.value)
  router.push('/report')
}

// 返回
function onBack() {
  showDialog({
    title: '提示',
    message: '确定退出本次闯关吗？退出后答题记录不会保存。',
    showCancelButton: true
  })
    .then(() => router.push('/'))
    .catch(() => {})
}

onMounted(async () => {
  // 仅使用 pinia 中的 quizData（本页面只用于真实闯关，历史详情走 /quiz-detail）
  if (quizStore.quizData) {
    quizData.value = quizStore.quizData
    // 初始化状态数组
    const len = quizStore.quizData.questions.length
    submittedFlags.value = new Array(len).fill(false)
    correctFlags.value = new Array(len).fill(false)
    loading.value = false
    questionStartTime = Date.now()
    return
  }

  // 没有数据
  loading.value = false
  showToast('未找到题目数据')
  setTimeout(() => router.push('/'), 800)
})
</script>

<style scoped>
/* ===== 页面容器 ===== */
.quiz-page {
  background: #f8f9fb;
  min-height: 100vh;
  padding-bottom: 120px;
}

/* ===== 加载中 ===== */
.loading-box {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 60vh;
  padding: 0 16px;
}

.loading-card {
  background: #fff;
  border-radius: 16px;
  padding: 32px 24px;
  text-align: center;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
}

.loading-text {
  font-size: 14px;
  color: #6c7b6c;
  margin-top: 12px;
}

/* ===== HUD 区 ===== */
.quiz-hud {
  padding: 12px 16px 0;
  max-width: 480px;
  margin: 0 auto;
}

.hud-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.hud-back {
  display: flex;
  align-items: center;
  gap: 2px;
  background: #fff;
  border: 1px solid #e1e2e4;
  border-radius: 8px;
  padding: 6px 10px;
  font-size: 13px;
  font-weight: 500;
  color: #191c1e;
  cursor: pointer;
  transition: background 0.2s;
}

.hud-back:hover {
  background: #f2f4f6;
}

.back-icon {
  font-size: 18px;
  font-weight: 300;
}

.hud-count {
  flex: 1;
  text-align: center;
  font-size: 14px;
  font-weight: 700;
  color: #191c1e;
}

.hud-xp {
  font-size: 12px;
  font-weight: 700;
  color: #5c4300;
  background: rgba(247, 190, 54, 0.18);
  padding: 4px 10px;
  border-radius: 10px;
}

.hud-progress-bar {
  width: 100%;
  height: 6px;
  background: #e1e2e4;
  border-radius: 3px;
  overflow: hidden;
  margin-bottom: 8px;
}

.hud-progress-bar span {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #07c160, #45e17c);
  border-radius: 3px;
  transition: width 0.5s ease;
}

/* 分题进度指示 */
.quiz-dots {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}

.quiz-dot {
  width: 14px;
  height: 14px;
  border-radius: 4px;
  flex-shrink: 0;
  transition: all 0.2s;
}

.dot-empty {
  background: #edeef0;
  border: 1px solid #e1e2e4;
}

.dot-cur {
  background: #214ae2;
  border: 2px solid #214ae2;
  width: 18px;
  height: 18px;
  box-shadow: 0 0 0 3px rgba(33, 74, 226, 0.15);
}

.dot-ok {
  background: #45e17c;
  border: 1px solid #45e17c;
}

.dot-bad {
  background: #ff6b9d;
  border: 1px solid #ff6b9d;
}

/* ===== 底部操作 ===== */
.quiz-bottom {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  max-width: 480px;
  margin: 0 auto;
  padding: 12px 16px;
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
  background: linear-gradient(to top, #ffffff 70%, rgba(255, 255, 255, 0.85) 100%);
  backdrop-filter: blur(8px);
  border-top: 1px solid #e1e2e4;
  z-index: 50;
}

/* 通用按钮 */
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 12px 20px;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
}

.btn-block {
  width: 100%;
}

.btn:active:not(:disabled) {
  transform: scale(0.97);
}

.btn-primary {
  background: #07c160;
  color: #fff;
  box-shadow: 0 4px 12px rgba(7, 193, 96, 0.3);
}

.btn-primary:hover:not(:disabled) {
  background: #06ad56;
}

.btn-disabled {
  background: #edeef0;
  color: #6c7b6c;
  cursor: not-allowed;
}

.btn-arrow {
  font-size: 18px;
  font-weight: 300;
}

/* 完成提示 */
.clear-card {
  margin: 16px;
  background: linear-gradient(135deg, rgba(7, 193, 96, 0.1) 0%, #fff 100%);
  border: 1px solid #45e17c;
  border-radius: 16px;
  padding: 16px;
  text-align: center;
}

.clear-title {
  font-size: 16px;
  font-weight: 700;
  color: #005225;
  margin-bottom: 4px;
}

.clear-desc {
  font-size: 14px;
  color: #3d4a3d;
}

/* ===== 空状态 ===== */
.empty-box {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 60vh;
  padding: 0 16px;
}

.empty-card {
  background: #fff;
  border-radius: 16px;
  padding: 32px 24px;
  text-align: center;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.empty-text {
  font-size: 16px;
  color: #6c7b6c;
  margin-bottom: 16px;
}
</style>