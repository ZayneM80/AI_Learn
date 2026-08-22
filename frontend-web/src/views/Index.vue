<template>
  <div class="index-page">
    <!-- Hero 横幅 -->
    <section class="hero-section">
      <div class="hero-banner">
        <img
          v-if="heroImgUrl"
          :src="heroImgUrl"
          alt="Zayne AI"
          @error="onHeroImgError"
        />
        <div class="hero-banner-mask">
          <span class="hero-banner-label">闯关学习</span>
        </div>
      </div>
      <div class="hero-text">
        <h2 class="hero-title">Zayne AI 闯关学习</h2>
        <p class="hero-subtitle">闯关式 AI 学习，升级你的知识</p>
        <p class="hero-desc">输入想学的知识 → 选择难度 → AI 出题闯关</p>
      </div>
      <div class="hero-tags">
        <div class="hero-tag tag-blue">
          <span class="tag-icon">🎯</span>闯关
        </div>
        <div class="hero-tag tag-yellow">
          <span class="tag-icon">⭐</span>经验
        </div>
        <div class="hero-tag tag-green">
          <span class="tag-icon">🔓</span>解锁
        </div>
      </div>
    </section>

    <!-- 出题表单卡片 -->
    <form class="form-card" @submit.prevent="onStart">
      <!-- 未登录提示横幅 -->
      <div v-if="!userStore.isLogin" class="login-notice" @click="openLogin('login')">
        <span class="notice-icon">🔒</span>
        <span class="notice-text">登录后可使用 AI 出题闯关</span>
        <span class="notice-btn">登录 ›</span>
      </div>

      <!-- 知识输入 -->
      <div class="form-group">
        <label class="form-label">
          <span class="label-icon">✏️</span>知识输入区
        </label>
        <textarea
          v-model="form.user_input"
          class="form-textarea"
          rows="4"
          placeholder="例如：Vue3 响应式原理 / Java 多线程并发..."
          required
        ></textarea>
      </div>

      <!-- 题目数量 -->
      <div class="form-group">
        <label class="form-label">题目数量选择</label>
        <div class="count-options">
          <div
            v-for="n in [3, 5, 8, 10]"
            :key="n"
            :class="['count-opt', form.question_count === n ? 'active' : '']"
            @click="form.question_count = n"
          >{{ n }}题</div>
        </div>
      </div>

      <!-- 难度选择 -->
      <div class="form-group">
        <label class="form-label">难度选择</label>
        <div class="diff-options">
          <div
            :class="['diff-opt', form.difficulty === 'easy' ? 'diff-easy' : '']"
            @click="form.difficulty = 'easy'"
          >简单</div>
          <div
            :class="['diff-opt', form.difficulty === 'medium' ? 'diff-medium' : '']"
            @click="form.difficulty = 'medium'"
          >中等</div>
          <div
            :class="['diff-opt', form.difficulty === 'hard' ? 'diff-hard' : '']"
            @click="form.difficulty = 'hard'"
          >困难</div>
          <div
            :class="['diff-opt', form.difficulty === 'mixed' ? 'diff-mixed' : '']"
            @click="form.difficulty = 'mixed'"
          >混合</div>
        </div>
      </div>

      <!-- 知识库文档（点击时懒加载 + 未登录打开登录）-->
      <div class="form-row form-row-link" @click="onDocFieldClick">
        <div class="form-row-left">
          <span class="form-label-sm">知识库文档</span>
          <span class="form-value">{{ docTitle }}</span>
        </div>
        <span class="form-arrow">›</span>
      </div>

      <!-- 主按钮 -->
      <button
        type="submit"
        class="btn-primary"
        :disabled="syncLoading"
      >
        <van-loading v-if="syncLoading" size="16px" color="#fff" />
        <span v-else>▶ 开始闯关</span>
        <span v-if="syncLoading" class="btn-loading-text ml-8">出题中 30~60s</span>
      </button>

      <!-- 异步按钮 -->
      <button
        type="button"
        class="btn-secondary"
        :disabled="asyncLoading"
        @click="onAsyncStart"
      >
        <van-loading v-if="asyncLoading" size="16px" color="#07c160" />
        <span v-else>✦ 后台生成</span>
        <span v-if="asyncLoading" class="btn-loading-text ml-8">生成中...</span>
      </button>
    </form>

    <!-- 底部区域：历史 + 知识库入口 -->
    <section class="bottom-section">
      <div class="bottom-col">
        <h3 class="bottom-title">
          <span class="title-icon">🕐</span>最近闯关历史
        </h3>
        <div class="history-list">
          <template v-if="!userStore.isLogin">
            <div
              v-for="n in 3"
              :key="'g-' + n"
              class="history-item history-item--placeholder"
              @click="openLogin('login')"
            >
              <div class="history-info">
                <span class="history-title history-title--dim">登录后查看闯关记录</span>
                <span class="history-time history-time--dim">点击此处立即登录 →</span>
              </div>
              <span class="history-score score-pending">— —</span>
            </div>
          </template>
          <template v-else-if="recentHistory.length">
            <div
              v-for="item in recentHistory"
              :key="item.quiz_id"
              class="history-item"
              @click="onHistoryItemClick(item)"
            >
              <div class="history-info">
                <span class="history-title">{{ item.title }}</span>
                <span class="history-time">{{ formatRelativeTime(item.created_at) }}</span>
              </div>
              <span :class="['history-score', scoreClass(item)]">
                {{ formatScore(item) }}
              </span>
            </div>
          </template>
          <template v-else>
            <div
              class="history-item history-item--placeholder"
              @click="$router.push('/')"
            >
              <div class="history-info">
                <span class="history-title history-title--dim">还没有闯关记录</span>
                <span class="history-time history-time--dim">去首页出第一道题 →</span>
              </div>
              <span class="history-score score-pending">— —</span>
            </div>
          </template>
        </div>
      </div>

      <div class="bottom-col">
        <h3 class="bottom-title">
          <span class="title-icon">📖</span>快速入口
        </h3>
        <div
          class="kb-shortcut"
          @click="userStore.isLogin ? $router.push('/knowledge') : openLogin('login')"
        >
          <div class="kb-text">
            <span class="kb-title">📚 知识库</span>
            <span class="kb-desc">复习错题与知识点</span>
          </div>
          <div class="kb-arrow">→</div>
        </div>
      </div>
    </section>

    <div class="safe-bottom"></div>

    <!-- 异步任务弹窗 -->
    <div v-if="taskDialogShow" class="modal-mask" @click.self="taskDialogShow = false">
      <div class="modal-card">
        <div class="modal-title">后台生成中</div>
        <div class="modal-body">
          <van-loading size="24px" color="#07c160" vertical />
          <div class="modal-status">{{ taskStatusText }}</div>
          <div class="modal-tip">每 2 秒自动刷新进度</div>
        </div>
      </div>
    </div>

    <!-- 文档选择器 -->
    <van-popup v-model:show="showDocPicker" position="bottom">
      <van-picker
        :columns="docColumns"
        @confirm="onDocConfirm"
        @cancel="showDocPicker = false"
        title="选择知识库文档"
      />
    </van-popup>

    <!-- 登录 / 注册弹窗 -->
    <div v-if="loginShow" class="modal-mask" @click.self="loginShow = false">
      <div class="modal-card">
        <div class="modal-header">
          <h3 class="modal-title">{{ loginMode === 'login' ? '登录' : '注册' }}</h3>
          <span class="modal-close" @click="loginShow = false">✕</span>
        </div>
        <form class="auth-form" @submit.prevent="onLoginSubmit">
          <div v-if="loginTip" class="auth-tip auth-tip--warn">
            {{ loginTip }}
          </div>
          <label class="auth-label">账号</label>
          <input
            v-model="loginForm.username"
            class="auth-input"
            placeholder="请输入账号"
            required
          />
          <label class="auth-label">密码</label>
          <input
            v-model="loginForm.password"
            type="password"
            class="auth-input"
            placeholder="请输入密码"
            required
          />
          <button
            type="submit"
            class="btn btn-primary btn-block"
            :disabled="loginLoading"
          >
            <van-loading v-if="loginLoading" size="16px" color="#fff" />
            <span v-else>{{ loginMode === 'login' ? '登录' : '注册并登录' }}</span>
          </button>
          <button
            type="button"
            class="btn btn-secondary btn-block"
            @click="loginMode = loginMode === 'login' ? 'register' : 'login'"
          >
            {{ loginMode === 'login' ? '切换到注册' : '切换到登录' }}
          </button>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { generateQuiz, generateQuizAsync, getQuizHistory, getQuizTaskStatus, listDocuments } from '@/api'
import { useQuizStore } from '@/stores/quiz'
import { useUserStore } from '@/stores/user'
import type { KbDocument, QuizData, QuizHistoryItem } from '@/api/types'

const router = useRouter()
const quizStore = useQuizStore()
const userStore = useUserStore()

// ===== 首页底部历史记录 =====
const recentHistory = ref<QuizHistoryItem[]>([])

async function loadRecentHistory() {
  if (!userStore.isLogin) {
    recentHistory.value = []
    return
  }
  try {
    const list = await getQuizHistory(1, 3)
    recentHistory.value = list?.items || []
  } catch {
    recentHistory.value = []
  }
}

// 格式化正确率 → 显示"XX 分"或"未完成"
function formatScore(item: QuizHistoryItem): string {
  if (item.accuracy === undefined || item.accuracy === null) return '未完成'
  return `${Math.round(item.accuracy)} 分`
}
function scoreClass(item: QuizHistoryItem): string {
  if (item.accuracy === undefined || item.accuracy === null) return 'score-pending'
  const a = item.accuracy
  if (a >= 85) return 'score-high'
  if (a >= 60) return 'score-mid'
  return 'score-fail'
}
// 格式化相对时间
function formatRelativeTime(dateStr: string): string {
  if (!dateStr) return ''
  const diff = Date.now() - new Date(dateStr).getTime()
  const min = 60 * 1000, hour = 60 * min, day = 24 * hour
  if (diff < min) return '刚刚'
  if (diff < hour) return `${Math.floor(diff / min)} 分钟前`
  if (diff < day) return `${Math.floor(diff / hour)} 小时前`
  if (diff < 2 * day) return '昨天'
  if (diff < 30 * day) return `${Math.floor(diff / day)} 天前`
  const d = new Date(dateStr)
  return `${d.getMonth() + 1}月${d.getDate()}日`
}
// 点击历史条目 -> 独立闯关详情页
function onHistoryItemClick(item: QuizHistoryItem) {
  if (!userStore.isLogin) {
    openLogin('login')
    return
  }
  router.push({ path: '/quiz-detail', query: { quizId: item.quiz_id } })
}

// ===== Hero Banner 像素图 =====
const HERO_PROMPT = encodeURIComponent(
  '8-bit pixel art, retro arcade AI learning screen, neon cyan and deep indigo background, cute 8-bit robot mascot, game HUD frame with ZAYNE letters, limited NES palette, no anti-aliasing, sprite style, hard edges'
)
const heroImgUrl = ref(
  `https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=${HERO_PROMPT}&image_size=landscape_16_9`
)
function onHeroImgError() {
  // 加载失败时隐藏图片区域，不影响功能
  heroImgUrl.value = ''
}

// 表单数据
const form = ref({
  user_input: '',
  question_count: 5,
  difficulty: 'mixed' as 'easy' | 'medium' | 'hard' | 'mixed',
  doc_id: '' as string
})

const syncLoading = ref(false)
const asyncLoading = ref(false)

// 知识库文档
const documents = ref<KbDocument[]>([])
const showDocPicker = ref(false)

// 已选文档标题
const docTitle = computed(() => {
  if (!form.value.doc_id) return '不使用知识库文档'
  const doc = documents.value.find((d) => d.doc_id === form.value.doc_id)
  return doc ? doc.file_name : '不使用知识库文档'
})

// 文档选择列：Vant Picker 单列直接传 [{ text, value }] 数组即可，
// 这样 Picker 显示 text，confirm 时 selectedOptions[0].value 才是 doc_id
const docColumns = computed(() => {
  const ready = documents.value.filter((d) => d.status === 'ready')
  return [
    { text: '不使用知识库文档', value: '' },
    ...ready.map((d) => ({
      text: `${d.file_name}（${d.chunk_count ?? 0} 块）`,
      value: d.doc_id
    }))
  ]
})

// 打开文档选择器：未登录提示；列表为空就尝试懒加载
async function onDocFieldClick() {
  if (!userStore.isLogin) {
    openLogin('login')
    return
  }
  if (documents.value.length === 0) {
    await loadDocuments(true)
  }
  showDocPicker.value = true
}

// 文档选择确认：取 selectedOptions[0].value
function onDocConfirm({ selectedOptions }: { selectedOptions: Array<{ text: string; value: string }> }) {
  form.value.doc_id = selectedOptions?.[0]?.value || ''
  showDocPicker.value = false
}

// 加载文档列表（需登录）
const docLoading = ref(false)
async function loadDocuments(force = false) {
  if (!userStore.isLogin) return
  if (docLoading.value) return
  // 非强制刷新时，已有数据就不再重复请求
  if (!force && documents.value.length > 0) return
  docLoading.value = true
  try {
    const list = await listDocuments()
    documents.value = list || []
  } catch {
    // 静默失败
  } finally {
    docLoading.value = false
  }
}

onMounted(() => {
  loadDocuments()
  loadRecentHistory()
  window.addEventListener('open-login', onOpenLoginEvent)
  window.addEventListener('auth-expired', onAuthExpired)
})

// 登录状态改变时：历史记录 + 知识库文档一起刷新
watch(
  () => userStore.isLogin,
  (v) => {
    loadRecentHistory()
    if (v) loadDocuments(true)
  }
)

// 同步出题
async function onStart() {
  if (!form.value.user_input.trim()) {
    showToast('请输入想学的内容')
    return
  }
  if (!userStore.isLogin) {
    openLogin('login')
    return
  }
  syncLoading.value = true
  try {
    const quizData: QuizData = await generateQuiz({
      user_input: form.value.user_input,
      question_count: form.value.question_count,
      difficulty: form.value.difficulty,
      ...(form.value.doc_id ? { doc_id: form.value.doc_id } : {})
    })
    quizStore.setQuiz(quizData)
    router.push('/quiz')
  } catch (e) {
    // 错误已在拦截器 toast
  } finally {
    syncLoading.value = false
  }
}

// 异步出题 + 轮询
const taskDialogShow = ref(false)
const taskStatusText = ref('任务已提交...')
let pollTimer: ReturnType<typeof setInterval> | null = null

async function onAsyncStart() {
  if (!form.value.user_input.trim()) {
    showToast('请输入想学的内容')
    return
  }
  if (!userStore.isLogin) {
    openLogin('login')
    return
  }
  asyncLoading.value = true
  try {
    const { task_id } = await generateQuizAsync({
      user_input: form.value.user_input,
      question_count: form.value.question_count,
      difficulty: form.value.difficulty,
      ...(form.value.doc_id ? { doc_id: form.value.doc_id } : {})
    })
    asyncLoading.value = false
    taskStatusText.value = '任务已提交...'
    taskDialogShow.value = true
    startPolling(task_id)
  } catch {
    asyncLoading.value = false
  }
}

// 轮询任务状态
function startPolling(taskId: string) {
  stopPolling()
  let count = 0
  pollTimer = setInterval(async () => {
    count += 1
    try {
      const status = await getQuizTaskStatus(taskId)
      if (status.status === 'completed' && status.result) {
        stopPolling()
        taskDialogShow.value = false
        quizStore.setQuiz(status.result)
        router.push('/quiz')
      } else if (status.status === 'failed') {
        stopPolling()
        taskDialogShow.value = false
        showToast(status.error_message || '生成失败')
      } else {
        taskStatusText.value = status.status === 'running' ? 'AI 正在出题中...' : '任务排队中...'
      }
    } catch {
      // 单次失败不中断轮询，最多 60 次
      if (count > 60) {
        stopPolling()
        taskDialogShow.value = false
        showToast('轮询超时，请稍后重试')
      }
    }
  }, 2000)
}

function stopPolling() {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

// ===== 登录 / 注册弹窗 =====
const loginShow = ref(false)
const loginMode = ref<'login' | 'register'>('login')
const loginLoading = ref(false)
const loginTip = ref('')
const loginForm = ref({ username: '', password: '' })

function openLogin(mode: 'login' | 'register', tip?: string) {
  loginMode.value = mode
  loginTip.value = tip || ''
  loginShow.value = true
}

async function onLoginSubmit() {
  loginLoading.value = true
  try {
    if (loginMode.value === 'login') {
      await userStore.login(loginForm.value.username, loginForm.value.password)
    } else {
      await userStore.register(loginForm.value.username, loginForm.value.password)
    }
    showToast(loginMode.value === 'login' ? '登录成功' : '注册成功')
    loginShow.value = false
    loginForm.value = { username: '', password: '' }
    loadDocuments()
    loadRecentHistory()
  } catch {
    // 错误已在拦截器 toast
  } finally {
    loginLoading.value = false
  }
}

function onOpenLoginEvent() {
  openLogin('login')
}

function onAuthExpired(e: CustomEvent<{ message?: string }>) {
  loginMode.value = 'login'
  loginTip.value = e.detail?.message || ''
  loginShow.value = true
}

// 页面卸载时清理定时器
onBeforeUnmount(() => {
  stopPolling()
  window.removeEventListener('open-login', onOpenLoginEvent)
  window.removeEventListener('auth-expired', onAuthExpired)
})
</script>

<style scoped>
/* ===== 页面容器 ===== */
.index-page {
  background: #f8f9fb;
  padding: 16px 16px 120px;
  max-width: 480px;
  margin: 0 auto;
}

/* ===== Hero 横幅 ===== */
.hero-section {
  text-align: center;
  margin-bottom: 16px;
}
.hero-banner {
  position: relative;
  width: 100%;
  height: 140px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}
.hero-banner img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.hero-banner-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, transparent 40%, rgba(0, 0, 0, 0.5) 100%);
  display: flex;
  align-items: flex-end;
  padding: 12px 16px;
}
.hero-banner-label {
  color: #fff;
  font-weight: 700;
  font-size: 16px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}
.hero-text {
  margin-top: 12px;
}
.hero-title {
  font-size: 22px;
  font-weight: 700;
  color: #191c1e;
  margin: 0 0 4px;
  line-height: 28px;
}
.hero-subtitle {
  font-size: 14px;
  color: #3d4a3d;
  margin: 0 0 8px;
  line-height: 20px;
}
.hero-desc {
  display: inline-block;
  font-size: 12px;
  color: #005225;
  background: rgba(7, 193, 96, 0.1);
  padding: 4px 12px;
  border-radius: 12px;
  margin: 4px 0;
  line-height: 16px;
}
.hero-tags {
  display: flex;
  justify-content: center;
  gap: 8px;
  margin-top: 12px;
}
.hero-tag {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 500;
  padding: 6px 10px;
  border-radius: 8px;
  border: 1px solid;
}
.tag-icon { font-size: 14px; }
.tag-blue {
  color: #0033c2;
  background: rgba(67, 101, 251, 0.08);
  border-color: #b9c3ff;
}
.tag-yellow {
  color: #5c4300;
  background: rgba(247, 190, 54, 0.12);
  border-color: #f7be36;
}
.tag-green {
  color: #005225;
  background: rgba(7, 193, 96, 0.1);
  border-color: #45e17c;
}

/* ===== 表单卡片 ===== */
.form-card {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.form-label {
  font-size: 12px;
  font-weight: 700;
  color: #191c1e;
  display: flex;
  align-items: center;
  gap: 4px;
  line-height: 16px;
}
.label-icon { font-size: 16px; }
.form-textarea {
  width: 100%;
  border: 1px solid #bbcbba;
  border-radius: 8px;
  background: #f8f9fb;
  padding: 10px 12px;
  font-size: 14px;
  font-family: inherit;
  color: #191c1e;
  line-height: 20px;
  resize: none;
  box-sizing: border-box;
  transition: border-color 0.2s;
}
.form-textarea:focus {
  outline: none;
  border-color: #07c160;
  box-shadow: 0 0 0 3px rgba(7, 193, 96, 0.15);
}
.form-textarea::placeholder {
  color: #6c7b6c;
}

/* 题目数量 */
.count-options {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}
.count-opt {
  text-align: center;
  padding: 6px 0;
  border-radius: 8px;
  border: 1px solid #e1e2e4;
  background: #f8f9fb;
  font-size: 12px;
  color: #3d4a3d;
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
}
.count-opt:hover { background: #edeef0; }
.count-opt.active {
  background: #07c160;
  color: #fff;
  border-color: #07c160;
  font-weight: 600;
}

/* 难度选择 */
.diff-options {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}
.diff-opt {
  text-align: center;
  padding: 8px 0;
  border-radius: 8px;
  border: 1px solid #e1e2e4;
  background: #f8f9fb;
  font-size: 12px;
  color: #6c7b6c;
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
  font-weight: 500;
}
.diff-opt:hover { background: #edeef0; }
.diff-opt.diff-easy {
  background: rgba(7, 193, 96, 0.12);
  color: #005225;
  border-color: #07c160;
  font-weight: 600;
}
.diff-opt.diff-medium {
  background: rgba(247, 190, 54, 0.15);
  color: #5c4300;
  border-color: #f7be36;
  font-weight: 600;
}
.diff-opt.diff-hard {
  background: rgba(186, 26, 26, 0.1);
  color: #93000a;
  border-color: #ba1a1a;
  font-weight: 600;
}
.diff-opt.diff-mixed {
  background: rgba(67, 101, 251, 0.1);
  color: #0033c2;
  border-color: #4365fb;
  font-weight: 600;
}

/* 开关行 */
.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 0;
  border-top: 1px solid #e1e2e4;
}
.form-label-sm {
  font-size: 12px;
  font-weight: 700;
  color: #191c1e;
  line-height: 16px;
}
.form-value {
  font-size: 12px;
  color: #6c7b6c;
  line-height: 16px;
}
.form-row-link {
  cursor: pointer;
}
.form-row-left {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.form-arrow {
  font-size: 20px;
  color: #6c7b6c;
  font-weight: 300;
}

/* 自定义开关 */
.custom-switch {
  position: relative;
  width: 48px;
  height: 28px;
  background: #e1e2e4;
  border-radius: 14px;
  cursor: pointer;
  transition: background 0.3s;
  flex-shrink: 0;
}
.custom-switch.on {
  background: #07c160;
}
.switch-thumb {
  position: absolute;
  top: 2px;
  left: 2px;
  width: 24px;
  height: 24px;
  background: #fff;
  border-radius: 50%;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.15);
  transition: transform 0.3s cubic-bezier(0.3, 1.05, 0.4, 1.05);
}
.custom-switch.on .switch-thumb {
  transform: translateX(20px);
}

/* 按钮 */
.btn-primary {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  background: #07c160;
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  padding: 12px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  margin-top: 4px;
}
.btn-primary:hover:not(:disabled) {
  background: #06ad56;
}
.btn-primary:active:not(:disabled) {
  transform: scale(0.98);
}
.btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.btn-secondary {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  background: transparent;
  color: #07c160;
  font-size: 14px;
  font-weight: 600;
  padding: 12px;
  border: 1px solid #07c160;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-secondary:hover:not(:disabled) {
  background: rgba(7, 193, 96, 0.08);
}
.btn-secondary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.btn-loading-text {
  font-size: 13px;
  font-weight: 400;
}
.ml-8 { margin-left: 8px; }

/* ===== 底部区域 ===== */
.bottom-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 16px;
}
.bottom-col {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.bottom-title {
  font-size: 14px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  line-height: 20px;
}
.title-icon { font-size: 16px; }

/* 历史列表 */
.history-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.history-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  border: 1px solid #e1e2e4;
  border-radius: 8px;
  padding: 10px 12px;
  cursor: pointer;
  transition: background 0.2s;
}
.history-item:hover {
  background: #f8f9fb;
}
.history-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.history-title {
  font-size: 12px;
  font-weight: 700;
  color: #191c1e;
  line-height: 16px;
}
.history-time {
  font-size: 10px;
  color: #6c7b6c;
  line-height: 12px;
}
.history-score {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 10px;
  line-height: 14px;
}
.score-high {
  background: rgba(7, 193, 96, 0.12);
  color: #005225;
}
.score-mid {
  background: rgba(247, 190, 54, 0.15);
  color: #5c4300;
}
.score-pending {
  background: #edeef0;
  color: #6c7b6c;
}
.score-fail {
  background: rgba(255, 107, 157, 0.12);
  color: #93000a;
}
/* 历史项占位（未登录 / 无记录）样式 */
.history-item--placeholder:hover {
  background: #edeef0;
}
.history-title--dim {
  color: #6c7b6c !important;
  opacity: 0.85;
}
.history-time--dim {
  color: #07c160 !important;
  font-weight: 600;
}

/* 知识库快捷入口 */
.kb-shortcut {
  background: linear-gradient(135deg, #dee1ff 0%, #f8f9fb 100%);
  border: 1px solid #b9c3ff;
  border-radius: 12px;
  padding: 14px 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  cursor: pointer;
  transition: box-shadow 0.2s;
  flex: 1;
  min-height: 90px;
}
.kb-shortcut:hover {
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.08);
}
.kb-text {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.kb-title {
  font-size: 14px;
  font-weight: 700;
  color: #001257;
  line-height: 20px;
}
.kb-desc {
  font-size: 12px;
  color: #3d4a3d;
  line-height: 16px;
}
.kb-arrow {
  width: 36px;
  height: 36px;
  background: #fff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  color: #214ae2;
  font-weight: 700;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
}

/* ===== 弹窗 ===== */
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 300;
  padding: 24px;
}
.modal-card {
  width: 100%;
  max-width: 320px;
  background: #fff;
  border-radius: 16px;
  padding: 24px 20px;
  text-align: center;
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.15);
}
.modal-title {
  font-size: 16px;
  font-weight: 700;
  color: #191c1e;
  margin-bottom: 16px;
}
.modal-body {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 8px 0;
}
.modal-status {
  font-size: 14px;
  color: #191c1e;
  margin-top: 8px;
}
.modal-tip {
  font-size: 12px;
  color: #6c7b6c;
  margin-top: 4px;
}

/* 底部安全区 */
.safe-bottom {
  height: 20px;
}

/* ===== 未登录提示横幅 ===== */
.login-notice {
  display: flex;
  align-items: center;
  gap: 8px;
  background: linear-gradient(135deg, #fff4e5 0%, #fff8f0 100%);
  border: 1px solid #ffd9a3;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 4px;
  cursor: pointer;
  transition: all 0.2s;
}
.login-notice:hover {
  background: linear-gradient(135deg, #ffeccc 0%, #fff3e0 100%);
}
.notice-icon {
  font-size: 18px;
}
.notice-text {
  flex: 1;
  font-size: 13px;
  font-weight: 500;
  color: #7a4a00;
}
.notice-btn {
  font-size: 13px;
  font-weight: 700;
  color: #07c160;
}

/* ===== 登录弹窗 ===== */
.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
.modal-close {
  font-size: 18px;
  color: #6c7b6c;
  cursor: pointer;
  padding: 4px 8px;
}
.modal-title {
  font-size: 17px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
  text-align: center;
  flex: 1;
}
.auth-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.auth-label {
  font-size: 13px;
  font-weight: 600;
  color: #191c1e;
  line-height: 18px;
}
.auth-input {
  width: 100%;
  border: 1px solid #bbcbba;
  border-radius: 10px;
  background: #f8f9fb;
  padding: 10px 12px;
  font-size: 14px;
  font-family: inherit;
  color: #191c1e;
  line-height: 20px;
  box-sizing: border-box;
  transition: border-color 0.2s;
}
.auth-input:focus {
  outline: none;
  border-color: #07c160;
  box-shadow: 0 0 0 3px rgba(7, 193, 96, 0.15);
}
.auth-input::placeholder {
  color: #6c7b6c;
}
.btn-block {
  width: 100%;
}
.btn-primary {
  background: #07c160;
  color: #fff;
}
.btn-primary:hover {
  background: #06ad56;
}
.btn-secondary {
  background: #fff;
  color: #07c160;
  border: 1px solid #07c160;
}
</style>