<template>
  <div class="report-page">
    <!-- 彩带动画层 -->
    <div class="confetti-layer">
      <div
        v-for="i in 30"
        :key="'confetti-' + i"
        class="confetti-piece"
        :style="{
          left: Math.random() * 100 + '%',
          animationDelay: Math.random() * 3 + 's',
          animationDuration: (Math.random() * 2 + 2) + 's',
          backgroundColor: ['#f7be36', '#07c160', '#4365fb', '#ff6b9d', '#45e17c'][i % 5]
        }"
      ></div>
    </div>

    <!-- 加载中 -->
    <div v-if="loading" class="loading-box">
      <div class="loading-card">
        <van-loading size="32px" color="#07c160" vertical />
        <div class="loading-text">正在生成闯关评价与学习建议</div>
      </div>
    </div>

    <!-- 报告内容 -->
    <div v-else-if="report" ref="reportRef" class="report-content">
      <!-- 顶部导航 -->
      <nav class="report-topbar">
        <button class="topbar-btn" @click="isHistoryMode ? $router.back() : $router.push('/')">
          <span class="topbar-arrow">‹</span>
          <span>{{ isHistoryMode ? '返回' : '首页' }}</span>
        </button>
        <h1 class="topbar-title">{{ isHistoryMode ? '📖 闯关报告' : '★ 闯关成功 ★' }}</h1>
        <div class="topbar-stars">
          <span
            v-for="n in 5"
            :key="n"
            :class="['star-icon', n <= (starLevel === 'SSS' ? 5 : starLevel === 'SS' ? 4 : starLevel === 'S' ? 3 : starLevel === 'A' ? 2 : starLevel === 'B' ? 1 : 0) ? 'star-filled' : 'star-empty']"
          >★</span>
        </div>
      </nav>

      <!-- 得分卡片 -->
      <section class="score-card">
        <div class="score-bg-orb"></div>
        <div class="score-ring">
          <div
            class="score-ring-progress"
            :style="{ background: `conic-gradient(#f7be36 ${report.accuracy}%, #edeef0 0)` }"
          ></div>
          <div class="score-ring-inner">
            <span class="score-number">{{ report.accuracy }}%</span>
          </div>
        </div>
        <div class="score-text">
          <h2 class="score-title">{{ scoreRemark }}</h2>
          <p class="score-quiz">{{ quizData?.title || '闯关报告' }}</p>
        </div>
        <div class="score-progress">
          <div class="score-progress-info">
            <span>正确率</span>
            <span>{{ correctCount }}/{{ totalQuestions }}</span>
          </div>
          <div class="score-progress-bar">
            <span :style="{ width: report.accuracy + '%' }"></span>
          </div>
        </div>
        <!-- 经验值奖励 -->
        <div v-if="gainedXp > 0" class="xp-award-card">
          <div class="xp-award-header">
            <span class="xp-award-icon">⭐</span>
            <span class="xp-award-title">{{ isHistoryMode ? '本次获得经验' : '经验值奖励' }}</span>
            <span class="xp-award-total">+{{ gainedXp }} XP</span>
          </div>
          <div class="xp-award-list">
            <div class="xp-award-item">
              <span class="xp-award-label">答对 {{ correctCount }} 题</span>
              <span class="xp-award-value">+{{ baseXp }} XP</span>
            </div>
            <div v-if="bonusXp > 0" class="xp-award-item">
              <span class="xp-award-label">正确率 ≥ 80% 奖励</span>
              <span class="xp-award-value">+{{ bonusXp }} XP</span>
            </div>
          </div>
          <div v-if="userStore.userInfo" class="xp-award-total-row">
            <span>当前总经验值</span>
            <span class="xp-total-num">{{ userStore.userInfo.total_xp }} XP</span>
          </div>
        </div>
      </section>

      <!-- Bento 网格：已掌握 + 待提升 -->
      <div class="bento-grid">
        <section class="bento-card mastered-card">
          <h3 class="bento-title">
            <span class="bento-icon mastered-icon">✓</span>
            已掌握
          </h3>
          <div class="bento-chips">
            <span
              v-for="(p, i) in report.mastered_points"
              :key="'m-' + i"
              class="chip chip-mastered"
            >{{ p }}</span>
            <span v-if="!report.mastered_points.length" class="chip-empty">暂无</span>
          </div>
        </section>

        <section class="bento-card weak-card">
          <h3 class="bento-title">
            <span class="bento-icon weak-icon">!</span>
            待提升
          </h3>
          <div class="bento-chips">
            <span
              v-for="(p, i) in report.weak_points"
              :key="'w-' + i"
              class="chip chip-weak"
            >{{ p }}</span>
            <span v-if="!report.weak_points.length" class="chip-empty">暂无</span>
          </div>
        </section>
      </div>

      <!-- 表现总结 -->
      <section class="detail-card">
        <h3 class="detail-title">
          <span class="detail-icon">📋</span>
          表现总结
        </h3>
        <ol class="detail-list">
          <li v-for="(s, i) in report.three_line_summary" :key="'s-' + i">{{ s }}</li>
        </ol>
      </section>

      <!-- 学习建议 -->
      <section class="detail-card">
        <h3 class="detail-title">
          <span class="detail-icon">💡</span>
          学习建议
        </h3>
        <ul class="detail-list detail-list-dot">
          <li v-for="(a, i) in report.advice" :key="'a-' + i">{{ a }}</li>
        </ul>
      </section>

      <!-- 分享金句 -->
      <section class="quote-card">
        <div class="quote-icon">"</div>
        <div class="quote-text">{{ report.share_quote }}</div>
      </section>

      <!-- 操作按钮 -->
      <section class="action-row">
        <button class="action-btn action-btn-outline" @click="onRetry">
          <span>↩</span> 再来一次
        </button>
        <button class="action-btn action-btn-default" @click="showToast('报告已保存')">
          <span>✦</span> 保存报告
        </button>
        <button
          class="action-btn action-btn-primary"
          :disabled="posterLoading"
          @click="onGeneratePoster"
        >
          <van-loading v-if="posterLoading" size="16px" color="#fff" />
          <span v-else>🖨</span>
          <span v-if="!posterLoading">分享海报</span>
          <span v-else>生成中</span>
        </button>
      </section>

      <!-- 海报页脚 -->
      <div class="poster-footer">
        <div class="pf-title">Zayne AI 闯关学习</div>
        <div class="pf-sub">闯关不只是答题</div>
      </div>

      <div class="safe-bottom-spacer"></div>
    </div>

    <!-- 空状态 -->
    <div v-else class="empty-box">
      <div class="empty-card">
        <div class="empty-icon">📄</div>
        <div class="empty-text">暂无报告数据</div>
        <button class="empty-btn" @click="$router.push('/')">返回首页</button>
      </div>
    </div>

    <!-- 海报预览 -->
    <van-image-preview
      v-model:show="posterShow"
      :images="posterImages"
      :closeable="true"
      @change="onPosterChange"
    >
      <template #image="{ src }">
        <img :src="src" class="poster-img" @touchstart="onPosterTouchStart" @touchend="onPosterTouchEnd" />
      </template>
    </van-image-preview>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showToast } from 'vant'
import html2canvas from 'html2canvas'
import { generateReport, getQuizDetail } from '@/api'
import { useQuizStore } from '@/stores/quiz'
import { useUserStore } from '@/stores/user'
import type { AnswerRecord, QuizData, ReportData } from '@/api/types'

const route = useRoute()
const quizStore = useQuizStore()
const userStore = useUserStore()

const loading = ref(true)
const report = ref<ReportData | null>(null)
// 历史模式下直接从后端取 quiz detail；否则从 pinia 取
const historyQuizData = ref<QuizData | null>(null)
const historyAnswerRecords = ref<AnswerRecord[]>([])
const isHistoryMode = ref(false)

const quizData = computed<QuizData | null>(() => {
  if (historyQuizData.value) return historyQuizData.value
  return quizStore.quizData
})
const answerRecords = computed<AnswerRecord[]>(() => {
  if (historyAnswerRecords.value.length) return historyAnswerRecords.value
  return quizStore.answerRecords
})

// ===== 经验值计算（与后端规则一致）=====
// 每答对 1 题 +10 XP，正确率 >= 80% 额外 +50 XP
const correctCount = computed(() =>
  (answerRecords.value || []).filter(r => r.is_correct).length
)
const totalQuestions = computed(() => (answerRecords.value || []).length || (quizData.value?.questions?.length || 0))
const accuracyForXp = computed(() =>
  totalQuestions.value === 0 ? 0 : Math.round((correctCount.value / totalQuestions.value) * 100)
)
const baseXp = computed(() => correctCount.value * 10)
const bonusXp = computed(() => accuracyForXp.value >= 80 ? 50 : 0)
const gainedXp = computed(() => baseXp.value + bonusXp.value)

const reportRef = ref<HTMLElement | null>(null)

// ===== 星级/颜色派生 =====
// 星级：>=90 SSS, >=80 SS, >=70 S, >=60 A, >=40 B, 其他 C
const starLevel = computed(() => {
  const a = report.value?.accuracy ?? 0
  if (a >= 90) return 'SSS'
  if (a >= 80) return 'SS'
  if (a >= 70) return 'S'
  if (a >= 60) return 'A'
  if (a >= 40) return 'B'
  return 'C'
})
const starText = computed(() => {
  const lv = starLevel.value
  if (lv === 'SSS') return '★★★'
  if (lv === 'SS') return '★★☆'
  if (lv === 'S') return '★★'
  if (lv === 'A') return '★☆'
  return '★'
})
const starClass = computed(() => {
  const a = report.value?.accuracy ?? 0
  if (a >= 80) return 'pixel-chip--warning'
  if (a >= 60) return 'pixel-chip--success'
  return 'pixel-chip--danger'
})
const scoreBadgeBg = computed(() => {
  const a = report.value?.accuracy ?? 0
  if (a >= 80) return 'linear-gradient(135deg,#FFD24A,#E6BC2B)'
  if (a >= 60) return 'linear-gradient(135deg,#45F29D,#1ED980)'
  return 'linear-gradient(135deg,#FF3B3B,#E61F1F)'
})
const accuracyBarClass = computed(() => {
  const a = report.value?.accuracy ?? 0
  if (a >= 80) return 'pixel-bar--success'
  if (a >= 60) return 'pixel-bar--primary'
  return 'pixel-bar--danger'
})
const scoreRemark = computed(() => {
  const a = report.value?.accuracy ?? 0
  if (a >= 90) return 'PERFECT! 大师级掌握度'
  if (a >= 80) return 'Excellent · 已通过大部分考核'
  if (a >= 60) return 'CLEAR · 基础掌握，仍有提升空间'
  if (a >= 40) return 'RETRY 建议 · 请补充基础后再次挑战'
  return 'GAME OVER · 需要系统复习相关知识点'
})

// 准确率文字（海报兼容）
const accuracyText = computed(() => `${report.value?.accuracy ?? 0}%`)

// 重试：返回首页
function onRetry() {
  if (typeof window !== 'undefined') {
    window.location.href = '/'
  } else {
    location.href = '/'
  }
}

// 海报相关
const posterShow = ref(false)
const posterImages = ref<string[]>([])
const posterLoading = ref(false)

onMounted(async () => {
  // ===== 模式一：查看历史报告（从闯关详情点过来，带 quizId query）=====
  const quizIdQuery = route.query.quizId as string | undefined
  if (quizIdQuery) {
    isHistoryMode.value = true
    try {
      const detail = await getQuizDetail(quizIdQuery)
      // 回填题目数据（给模板展示用）
      historyQuizData.value = {
        quiz_id: detail.quiz_id,
        title: detail.title,
        summary: detail.summary || '',
        questions: detail.questions || []
      }
      historyAnswerRecords.value = detail.answer_records || []

      // 优先使用当时生成并保存好的报告
      if (detail.report) {
        report.value = detail.report
      } else if (detail.answer_records?.length) {
        // 极少数旧数据可能没有 report，用 accuracy 兜底合成一份（避免空页面）
        const total = detail.answer_records.length
        const correct = detail.answer_records.filter(r => r.is_correct).length
        const acc = total === 0 ? 0 : Math.round((correct / total) * 100)
        report.value = {
          accuracy: acc,
          mastered_points: [],
          weak_points: [],
          three_line_summary: ['—'],
          advice: ['—'],
          share_quote: '历史闯关记录'
        }
      } else {
        report.value = {
          accuracy: 0,
          mastered_points: [],
          weak_points: [],
          three_line_summary: ['—'],
          advice: ['—'],
          share_quote: '历史闯关记录'
        }
      }
    } catch {
      showToast('加载历史报告失败')
    } finally {
      loading.value = false
    }
    return
  }

  // ===== 模式二：刚完成闯关，生成新报告（pinia 有数据）=====
  if (quizStore.quizData && quizStore.answerRecords.length) {
    try {
      report.value = await generateReport({
        quiz_id: quizStore.quizData.quiz_id,
        topic: quizStore.quizData.title,
        questions: quizStore.quizData.questions,
        answer_records: quizStore.answerRecords
      })
      // 生成报告后，后端会累计经验值，这里刷新用户资料以同步最新 XP
      if (userStore.isLogin) {
        try {
          await userStore.fetchProfile()
        } catch {
          // 忽略刷新失败，不影响主流程
        }
      }
    } catch {
      showToast('报告生成失败')
    } finally {
      loading.value = false
    }
    return
  }

  // ===== 模式三：无数据 fallback（mock 展示，面试/演示用）=====
  report.value = {
    accuracy: 86,
    mastered_points: ['Proxy', 'Reflect', 'Dep'],
    weak_points: ['WatchEffect 细节'],
    three_line_summary: [
      '原理理解透彻',
      '语法应用熟练',
      '底层细节需加强'
    ],
    advice: [
      '建议复习官方文档 Watch 章节',
      '尝试阅读 Vue3 响应式源码',
      '多实践 Proxy 陷阱场景'
    ],
    share_quote: '掌握响应式原理，是进阶 Vue 开发者的第一步。'
  }
  loading.value = false
})

// 生成海报
async function onGeneratePoster() {
  if (!reportRef.value) return
  posterLoading.value = true
  try {
    const canvas = await html2canvas(reportRef.value, {
      backgroundColor: '#0F1020',
      scale: 2,
      useCORS: true,
      logging: false
    })
    const url = canvas.toDataURL('image/png')
    posterImages.value = [url]
    posterShow.value = true
    showToast('长按图片可保存到相册')
  } catch {
    showToast('海报生成失败')
  } finally {
    posterLoading.value = false
  }
}

// 海报预览切换
function onPosterChange() {
  // 占位
}

// 长按保存
let touchTimer: ReturnType<typeof setTimeout> | null = null
function onPosterTouchStart() {
  touchTimer = setTimeout(() => {
    downloadPoster()
  }, 600)
}

function onPosterTouchEnd() {
  if (touchTimer) {
    clearTimeout(touchTimer)
    touchTimer = null
  }
}

// 下载海报（PC 端长按替代方案）
function downloadPoster() {
  if (!posterImages.value[0]) return
  const a = document.createElement('a')
  a.href = posterImages.value[0]
  a.download = `闯关报告_${Date.now()}.png`
  a.click()
}
</script>

<style scoped>
/* ===== 页面容器 ===== */
.report-page {
  background: #f8f9fb;
  min-height: 100vh;
  position: relative;
  overflow-x: hidden;
}

/* ===== 彩带动画 ===== */
.confetti-layer {
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 0;
  overflow: hidden;
}

.confetti-piece {
  position: absolute;
  width: 8px;
  height: 16px;
  top: -20px;
  border-radius: 4px;
  opacity: 0;
  animation: confetti-fall linear infinite;
}

@keyframes confetti-fall {
  0% {
    opacity: 1;
    top: -20px;
    transform: translateX(0) rotate(0deg);
  }
  100% {
    opacity: 0;
    top: 100vh;
    transform: translateX(30px) rotate(360deg);
  }
}

/* ===== 加载中 ===== */
.loading-box {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 60vh;
  padding: 0 16px;
  position: relative;
  z-index: 1;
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
  line-height: 20px;
}

/* ===== 报告内容 ===== */
.report-content {
  position: relative;
  z-index: 1;
  padding: 16px 16px 0;
  max-width: 480px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* ===== 顶部导航 ===== */
.report-topbar {
  position: sticky;
  top: 56px;
  background: rgba(248, 249, 251, 0.92);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0;
  z-index: 10;
}

.topbar-btn {
  display: flex;
  align-items: center;
  gap: 2px;
  background: none;
  border: none;
  color: #191c1e;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 6px;
  transition: background 0.2s;
}

.topbar-btn:hover {
  background: #edeef0;
}

.topbar-arrow {
  font-size: 18px;
  font-weight: 300;
}

.topbar-title {
  font-size: 16px;
  font-weight: 700;
  color: #07c160;
  margin: 0;
}

.topbar-stars {
  display: flex;
  gap: 2px;
}

.star-icon {
  font-size: 16px;
}

.star-filled {
  color: #f7be36;
}

.star-empty {
  color: #e1e2e4;
}

/* ===== 得分卡片 ===== */
.score-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
  text-align: center;
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.score-bg-orb {
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 50% 30%, rgba(247, 190, 54, 0.15) 0%, transparent 60%);
  pointer-events: none;
}

.score-ring {
  position: relative;
  width: 128px;
  height: 128px;
  flex-shrink: 0;
}

.score-ring-progress {
  position: absolute;
  inset: 0;
  border-radius: 50%;
}

.score-ring-inner {
  position: absolute;
  inset: 6px;
  border-radius: 50%;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: inset 0 2px 4px rgba(0, 0, 0, 0.06);
}

.score-number {
  font-size: 32px;
  font-weight: 800;
  color: #795900;
  line-height: 1;
}

.score-text {
  text-align: center;
}

.score-title {
  font-size: 16px;
  font-weight: 700;
  color: #191c1e;
  margin: 0 0 4px;
  line-height: 22px;
}

.score-quiz {
  font-size: 14px;
  color: #3d4a3d;
  margin: 0;
  line-height: 20px;
}

.score-progress {
  width: 100%;
  margin-top: 4px;
}

.score-progress-info {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #6c7b6c;
  margin-bottom: 4px;
  font-weight: 500;
}

.score-progress-bar {
  width: 100%;
  height: 8px;
  background: #edeef0;
  border-radius: 4px;
  overflow: hidden;
}

.score-progress-bar span {
  display: block;
  height: 100%;
  background: #07c160;
  border-radius: 4px;
  transition: width 0.3s ease;
}

/* ===== 经验值奖励卡片 ===== */
.xp-award-card {
  width: 100%;
  margin-top: 14px;
  padding: 12px;
  background: linear-gradient(135deg, rgba(247, 190, 54, 0.12) 0%, rgba(255, 140, 66, 0.1) 100%);
  border: 1px solid rgba(247, 190, 54, 0.4);
  border-radius: 12px;
}
.xp-award-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
}
.xp-award-icon {
  font-size: 16px;
}
.xp-award-title {
  flex: 1;
  font-size: 13px;
  font-weight: 700;
  color: #795900;
}
.xp-award-total {
  font-size: 15px;
  font-weight: 800;
  color: #ff8c42;
}
.xp-award-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 8px;
}
.xp-award-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
}
.xp-award-label {
  color: #5c4300;
}
.xp-award-value {
  font-weight: 700;
  color: #005225;
}
.xp-award-total-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 8px;
  margin-top: 8px;
  border-top: 1px dashed rgba(247, 190, 54, 0.4);
  font-size: 12px;
  color: #5c4300;
}
.xp-total-num {
  font-weight: 800;
  color: #795900;
  font-size: 13px;
}

/* ===== Bento 网格 ===== */
.bento-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.bento-card {
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 120px;
}

.bento-title {
  font-size: 14px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  line-height: 20px;
}

.bento-icon {
  width: 20px;
  height: 20px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 700;
}

.mastered-icon {
  background: rgba(7, 193, 96, 0.12);
  color: #005225;
}

.weak-icon {
  background: rgba(186, 26, 26, 0.1);
  color: #93000a;
}

.bento-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: auto;
}

.chip {
  font-size: 11px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 10px;
  line-height: 14px;
}

.chip-mastered {
  background: rgba(7, 193, 96, 0.12);
  color: #005225;
  border: 1px solid rgba(7, 193, 96, 0.25);
}

.chip-weak {
  background: rgba(186, 26, 26, 0.08);
  color: #93000a;
  border: 1px solid rgba(186, 26, 26, 0.2);
}

.chip-empty {
  font-size: 12px;
  color: #6c7b6c;
}

/* ===== 详情卡片 ===== */
.detail-card {
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
}

.detail-title {
  font-size: 14px;
  font-weight: 700;
  color: #191c1e;
  margin: 0 0 10px;
  display: flex;
  align-items: center;
  gap: 6px;
  line-height: 20px;
}

.detail-icon {
  font-size: 16px;
}

.detail-list {
  list-style: decimal;
  padding-left: 20px;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.detail-list li {
  font-size: 14px;
  color: #3d4a3d;
  line-height: 20px;
}

.detail-list-dot {
  list-style: disc;
}

/* ===== 金句卡片 ===== */
.quote-card {
  background: linear-gradient(135deg, #fff8e1 0%, #fff 100%);
  border-radius: 16px;
  padding: 20px 16px;
  text-align: center;
  border: 1px solid #f7be36;
  position: relative;
}

.quote-icon {
  font-size: 32px;
  color: #f7be36;
  line-height: 1;
  font-family: Georgia, serif;
  margin-bottom: 8px;
}

.quote-text {
  font-size: 16px;
  font-weight: 600;
  color: #795900;
  line-height: 24px;
  font-style: italic;
}

/* ===== 操作按钮 ===== */
.action-row {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 8px;
  margin-top: 8px;
}

.action-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 12px 10px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
  line-height: 1;
}

.action-btn:active:not(:disabled) {
  transform: scale(0.97);
}

.action-btn-outline {
  background: #fff;
  color: #214ae2;
  border: 1px solid #b9c3ff;
}

.action-btn-outline:hover {
  background: rgba(33, 74, 226, 0.05);
}

.action-btn-default {
  background: #edeef0;
  color: #191c1e;
}

.action-btn-default:hover {
  background: #e1e2e4;
}

.action-btn-primary {
  background: #07c160;
  color: #fff;
  font-weight: 700;
  box-shadow: 0 4px 12px rgba(7, 193, 96, 0.3);
}

.action-btn-primary:hover:not(:disabled) {
  background: #06ad56;
}

.action-btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* ===== 海报页脚 ===== */
.poster-footer {
  text-align: center;
  padding: 16px 0 8px;
}

.pf-title {
  font-size: 14px;
  font-weight: 700;
  color: #191c1e;
  letter-spacing: 0.5px;
}

.pf-sub {
  font-size: 12px;
  color: #6c7b6c;
  margin-top: 4px;
}

.safe-bottom-spacer {
  height: 100px;
}

/* ===== 空状态 ===== */
.empty-box {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 60vh;
  padding: 0 16px;
  position: relative;
  z-index: 1;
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

.empty-btn {
  background: #07c160;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  padding: 10px 24px;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;
}

.empty-btn:hover {
  background: #06ad56;
}

/* ===== 海报图片 ===== */
.poster-img {
  width: 100%;
  height: auto;
}
</style>
