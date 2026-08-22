<template>
  <div class="detail-page">
    <!-- 加载中 -->
    <div v-if="loading" class="loading-box">
      <div class="loading-card">
        <van-loading size="32px" color="#07c160" vertical />
        <div class="loading-text">正在加载闯关详情...</div>
      </div>
    </div>

    <!-- 详情内容 -->
    <template v-else-if="detail">
      <!-- 顶部栏 -->
      <nav class="detail-topbar">
        <button class="topbar-btn" @click="router.back()">
          <span class="topbar-arrow">‹</span>
          <span>返回</span>
        </button>
        <div class="topbar-title-wrap">
          <h1 class="topbar-title">{{ detail.title }}</h1>
          <div class="topbar-score">
            <span :class="['score-pill', scoreClass]">正确率 {{ overallAccuracy }}%</span>
            <span class="score-pill score-pill--plain">{{ correctCount }}/{{ detail.questions.length }} 题</span>
          </div>
        </div>
        <button class="topbar-btn topbar-btn--report" @click="goReport">
          <span>查看报告</span>
          <span class="topbar-arrow topbar-arrow--right">›</span>
        </button>
      </nav>

      <!-- 全题进度指示器（可点击跳转） -->
      <div class="detail-map">
        <div class="map-label">全部题目 · 点击即可跳转</div>
        <div class="map-dots">
          <span
            v-for="(q, i) in detail.questions"
            :key="q.id"
            :class="[
              'map-dot',
              userCorrectOf(i) === true ? 'dot-ok' : userCorrectOf(i) === false ? 'dot-bad' : 'dot-empty',
              i === currentIndex ? 'dot-current' : ''
            ]"
            @click="jumpTo(i)"
          >{{ i + 1 }}</span>
        </div>
      </div>

      <!-- 当前题卡（只读模式） -->
      <div v-if="currentQuestion" class="detail-q-wrap">
        <HistoryQuestionCard
          :question="currentQuestion"
          :index="currentIndex"
          :user-selected="userAnswersOf(currentIndex)"
          :is-correct="userCorrectOf(currentIndex)"
        />
      </div>

      <!-- 底部：上下题切换 + 报告入口 -->
      <div class="detail-bottom">
        <button
          class="btn btn-secondary"
          :disabled="currentIndex <= 0"
          @click="prevQuestion"
        >
          ‹ 上一题
        </button>
        <button
          class="btn btn-secondary"
          :disabled="currentIndex >= detail.questions.length - 1"
          @click="nextQuestion"
        >
          下一题 ›
        </button>
        <button
          class="btn btn-primary"
          @click="goReport"
        >
          📊 查看学习报告
        </button>
      </div>
    </template>

    <!-- 无数据 -->
    <div v-else class="empty-box">
      <div class="empty-card">
        <div class="empty-icon">❓</div>
        <div class="empty-text">没有找到该闯关记录</div>
        <button class="btn btn-primary" @click="$router.push('/profile')">返回我的</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getQuizDetail } from '@/api'
import type { AnswerRecord, QuizDetail, Question } from '@/api/types'
import HistoryQuestionCard from '@/components/HistoryQuestionCard.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const detail = ref<QuizDetail | null>(null)
const currentIndex = ref(0)

const quizId = computed(() => route.query.quizId as string | undefined)

const currentQuestion = computed<Question | null>(() => {
  return detail.value?.questions?.[currentIndex.value] ?? null
})

// 某题用户的选择
function userAnswersOf(i: number): string[] {
  const records = detail.value?.answer_records
  if (!records || !records[i]) return []
  return records[i]?.selected_answers || []
}

// 某题用户是否答对
function userCorrectOf(i: number): boolean | null {
  const records = detail.value?.answer_records
  if (!records || !records[i]) return null
  const r = records[i]
  return typeof r.is_correct === 'boolean' ? r.is_correct : null
}

const correctCount = computed(() => {
  const records = detail.value?.answer_records
  if (!records) return 0
  return records.filter(r => !!r.is_correct).length
})

const overallAccuracy = computed(() => {
  const total = detail.value?.questions?.length || 0
  if (total === 0) return 0
  return Math.round((correctCount.value / total) * 100)
})

const scoreClass = computed(() => {
  const a = overallAccuracy.value
  if (a >= 80) return 'score-pill--good'
  if (a >= 60) return 'score-pill--mid'
  return 'score-pill--bad'
})

function jumpTo(i: number) {
  currentIndex.value = i
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function prevQuestion() {
  if (currentIndex.value > 0) {
    currentIndex.value--
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}

function nextQuestion() {
  const total = detail.value?.questions?.length || 0
  if (currentIndex.value < total - 1) {
    currentIndex.value++
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}

function goReport() {
  if (!quizId.value) return
  router.push({ path: '/report', query: { quizId: quizId.value } })
}

onMounted(async () => {
  if (!quizId.value) {
    loading.value = false
    return
  }
  try {
    const d = await getQuizDetail(quizId.value)
    detail.value = d as unknown as QuizDetail
    // 默认从第 1 题开始（index 0），而不是从最后一题开始
    currentIndex.value = 0
  } catch (e) {
    showToast('加载闯关详情失败')
  } finally {
    loading.value = false
  }
})

// 供 HistoryQuestionCard 用的类型辅助
export type { AnswerRecord }
</script>

<style scoped>
.detail-page {
  background: #f8f9fb;
  min-height: 100vh;
  padding-bottom: 160px;
}

/* ========== 顶部栏 ========== */
.detail-topbar {
  position: sticky;
  top: 0;
  z-index: 50;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 12px;
  background: #fff;
  border-bottom: 1px solid #e1e2e4;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.03);
}
.topbar-btn {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 6px 10px;
  border-radius: 8px;
  background: #f8f9fb;
  border: 1px solid #e1e2e4;
  color: #3d4a3d;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
}
.topbar-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.topbar-btn--report {
  background: var(--primary, #07c160);
  color: #fff;
  border-color: var(--primary, #07c160);
}
.topbar-arrow {
  font-size: 18px;
  color: inherit;
  line-height: 1;
}
.topbar-arrow--right { transform: rotate(180deg); }

.topbar-title-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  min-width: 0;
}
.topbar-title {
  font-size: 15px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.topbar-score {
  display: flex;
  gap: 6px;
}
.score-pill {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 999px;
  line-height: 14px;
}
.score-pill--good {
  background: rgba(7, 193, 96, 0.15);
  color: #005225;
}
.score-pill--mid {
  background: rgba(247, 190, 54, 0.2);
  color: #5c4300;
}
.score-pill--bad {
  background: rgba(255, 107, 157, 0.15);
  color: #93000a;
}
.score-pill--plain {
  background: #edeef0;
  color: #3d4a3d;
}

/* ========== 题目分布图 ========== */
.detail-map {
  margin: 14px 12px 0;
  background: #fff;
  border: 1px solid #e1e2e4;
  border-radius: 12px;
  padding: 12px;
}
.map-label {
  font-size: 12px;
  font-weight: 600;
  color: #6c7b6c;
  margin-bottom: 8px;
}
.map-dots {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.map-dot {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  border: 2px solid transparent;
  transition: transform 0.1s;
}
.map-dot:active { transform: scale(0.92); }
.map-dot.dot-current {
  border-color: #191c1e;
  box-shadow: 0 0 0 2px #fff, 0 0 0 4px #07c160;
}
.map-dot.dot-ok {
  background: #45e17c;
  color: #00471f;
}
.map-dot.dot-bad {
  background: #ff6b9d;
  color: #fff;
}
.map-dot.dot-empty {
  background: #edeef0;
  color: #6c7b6c;
}

/* ========== 题卡容器 ========== */
.detail-q-wrap {
  margin: 14px 12px 0;
}

/* ========== 底部操作 ========== */
.detail-bottom {
  position: fixed;
  left: 50%;
  bottom: 0;
  transform: translateX(-50%);
  width: 100%;
  max-width: 480px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #e1e2e4;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  z-index: 50;
}
.detail-bottom > .btn-primary {
  grid-column: 1 / -1;
}

/* ========== 通用 loading / empty ========== */
.loading-box,
.empty-box {
  min-height: 70vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}
.loading-card,
.empty-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.05);
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  max-width: 320px;
  width: 100%;
}
.loading-text {
  color: #3d4a3d;
  font-size: 14px;
}
.empty-icon {
  font-size: 40px;
}
.empty-text {
  font-size: 14px;
  color: #6c7b6c;
}
</style>
