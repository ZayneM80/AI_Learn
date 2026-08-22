<template>
  <div class="profile-page">
    <!-- 顶部标题栏 -->
    <div class="profile-header">
      <h1 class="page-title">我的</h1>
      <button class="header-btn" @click="$router.push('/knowledge')">
        <span>📚</span>
      </button>
    </div>

    <!-- 未登录态 -->
    <template v-if="!userStore.isLogin">
      <section class="guest-card">
        <div class="guest-art">
          <img
            v-if="guestImgUrl"
            class="guest-img"
            :src="guestImgUrl"
            alt="未登录"
            @error="guestImgUrl = ''"
          />
          <div v-else class="guest-fallback">🎮</div>
        </div>
        <h2 class="guest-title">请先登录</h2>
        <p class="guest-desc">登录后可保存闯关历史、经验值与知识库文档</p>
        <div class="guest-btns">
          <button class="btn btn-primary" @click="openLogin('login')">登录</button>
          <button class="btn btn-secondary" @click="openLogin('register')">注册</button>
        </div>
      </section>

      <div class="guest-shortcuts">
        <div class="shortcut-item" @click="$router.push('/')">
          <span class="shortcut-icon icon-blue">▶</span>
          <span class="shortcut-text">去首页出题闯关</span>
          <span class="shortcut-arrow">›</span>
        </div>
        <div class="shortcut-item" @click="openLogin('login')">
          <span class="shortcut-icon icon-green">◆</span>
          <span class="shortcut-text">登录 / 注册账号</span>
          <span class="shortcut-arrow">›</span>
        </div>
      </div>
    </template>

    <!-- 已登录态 -->
    <template v-else>
      <!-- 用户卡片 -->
      <section class="user-card">
        <div class="user-avatar" @click="onAvatarClick">
          <img
            :src="userStore.userInfo?.avatar_url || defaultAvatar"
            referrerpolicy="no-referrer"
            @error="($event.target as HTMLImageElement).src = defaultAvatar"
          />
        </div>
        <div class="user-info">
          <div class="user-name-row" @click="onEditNickname">
            <span class="user-name">{{ userStore.userInfo?.nickname || 'Zayne' }}</span>
            <span class="user-level">LV.{{ userLevel }}</span>
          </div>
          <div class="user-xp-label">经验值</div>
          <div class="xp-bar">
            <span :style="{ width: xpPercent + '%' }"></span>
          </div>
          <div class="xp-meta">
            <span>{{ userStore.userInfo?.total_xp ?? 0 }} XP</span>
            <span>{{ xpPercent }}%</span>
          </div>
        </div>
      </section>

      <!-- 学习统计 -->
      <section class="stats-card">
        <div class="stat-item">
          <span class="stat-num">{{ userStore.userInfo?.quiz_count ?? 0 }}</span>
          <span class="stat-label">闯关次数</span>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <span class="stat-num">{{ userStore.userInfo?.correct_count ?? 0 }}</span>
          <span class="stat-label">答对题数</span>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <span class="stat-num" :style="{ color: accColor }">{{ Math.round(userStore.userInfo?.average_accuracy ?? 0) }}%</span>
          <span class="stat-label">平均正确率</span>
        </div>
      </section>

      <!-- 闯关历史（超过默认条数时折叠，支持展开/收起） -->
      <section class="history-section">
        <h3 class="section-title">
          <span class="section-icon">🕐</span>闯关历史
        </h3>
        <div class="history-card">
          <div
            v-for="item in displayHistory"
            :key="item.quiz_id"
            class="history-row"
            @click="onHistoryClick(item.quiz_id)"
          >
            <div class="history-icon" :class="item.accuracy >= 60 ? 'hi-ok' : 'hi-bad'">
              {{ item.accuracy >= 60 ? '✓' : '✗' }}
            </div>
            <div class="history-main">
              <span class="history-title">{{ item.title }}</span>
              <span class="history-meta">{{ item.question_count }}题 · {{ formatDate(item.created_at) }}</span>
            </div>
            <span :class="['history-score', item.accuracy >= 60 ? 'score-pass' : 'score-fail']">
              {{ item.accuracy }}%
            </span>
          </div>

          <!-- 折叠 / 展开按钮（仅在已有条目超过折叠阈值、且仍有数据时显示） -->
          <div
            v-if="historyList.length > HISTORY_COLLAPSE_LIMIT"
            class="history-toggle"
            @click="toggleHistoryExpand"
          >
            <span v-if="!historyExpanded">展开全部 {{ historyList.length }} 条 ↓</span>
            <span v-else>收起 ↑</span>
          </div>

          <div v-if="listLoading" class="history-extra">
            <van-loading size="16px" color="#07c160" />
            <span>加载中...</span>
          </div>
          <div v-else-if="!historyList.length && !listFinished" class="history-extra">
            还没有闯关记录，去首页出题吧～
          </div>
          <div v-else-if="listFinished && historyList.length" class="history-extra">
            — 已经到底了 —
          </div>
          <div v-else class="history-loadmore" @click="onLoadHistory">
            <span>点击加载更多 ↓</span>
          </div>
        </div>
      </section>

      <!-- 操作入口 -->
      <section class="menu-section">
        <div class="menu-card">
          <div class="menu-item" @click="$router.push('/knowledge')">
            <div class="menu-left">
              <span class="menu-icon icon-blue">📚</span>
              <span class="menu-text">知识库</span>
            </div>
            <span class="menu-arrow">›</span>
          </div>
          <div class="menu-item" @click="onEditNickname">
            <div class="menu-left">
              <span class="menu-icon icon-blue">✎</span>
              <span class="menu-text">修改昵称</span>
            </div>
            <span class="menu-arrow">›</span>
          </div>
          <div class="menu-item" @click="onAvatarClick">
            <div class="menu-left">
              <span class="menu-icon icon-blue">👤</span>
              <span class="menu-text">更换头像</span>
            </div>
            <span class="menu-arrow">›</span>
          </div>
          <div class="menu-item menu-item-danger" @click="onLogout">
            <div class="menu-left">
              <span class="menu-icon icon-red">⎋</span>
              <span class="menu-text">退出登录</span>
            </div>
          </div>
        </div>
      </section>
    </template>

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

    <!-- 修改昵称弹窗 -->
    <div v-if="nicknameShow" class="modal-mask" @click.self="nicknameShow = false">
      <div class="modal-card">
        <h3 class="modal-title">修改昵称</h3>
        <input
          v-model="nicknameInput"
          class="auth-input"
          placeholder="请输入新昵称"
        />
        <div class="modal-actions">
          <button class="btn btn-secondary" style="flex:1;" @click="nicknameShow = false">
            取消
          </button>
          <button class="btn btn-primary" style="flex:1;" @click="onNicknameConfirm">
            确认
          </button>
        </div>
      </div>
    </div>

    <!-- 头像选择（class 增加 TabBar 高度的底部安全区，避免被底部导航挡住） -->
    <van-action-sheet
      v-model:show="avatarShow"
      :actions="avatarActions"
      class="avatar-action-sheet"
      @select="onAvatarSelect"
    />

    <!-- 自定义头像上传：隐藏 input -->
    <input
      ref="avatarFileInput"
      type="file"
      accept="image/*"
      style="display:none;"
      @change="onAvatarFileChange"
    />

    <!-- 上传中遮罩 -->
    <div v-if="avatarUploading" class="upload-loading-mask">
      <div class="upload-loading-box">
        <div class="upload-spinner"></div>
        <div class="upload-loading-text">头像上传中...</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { useUserStore } from '@/stores/user'
import { getQuizHistory, uploadAvatar } from '@/api'
import type { QuizHistoryItem } from '@/api/types'

const router = useRouter()
const userStore = useUserStore()

// ===== 像素资源：INSERT COIN 街机插图 =====
const GUEST_PROMPT = encodeURIComponent(
  '8-bit pixel art, arcade cabinet glowing screen with INSERT COIN text flashing, neon cyan and pink, CRT scanlines, deep indigo background, limited NES palette, sprite style'
)
const guestImgUrl = ref(
  `https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=${GUEST_PROMPT}&image_size=portrait_4_3`
)

// 默认头像：像素风占位（square 像素小机器人）
const AVATAR_PROMPT = encodeURIComponent(
  '8-bit pixel art, cute robot portrait face, neon cyan eyes, deep indigo background, square avatar sprite, limited NES palette, no anti-aliasing'
)
const defaultAvatar =
  `https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=${AVATAR_PROMPT}&image_size=square`

// ===== 用户等级：按经验值分档 =====
const userLevel = computed(() => {
  const xp = userStore.userInfo?.total_xp ?? 0
  if (xp >= 5000) return 99
  if (xp >= 3000) return 50
  if (xp >= 1500) return 30
  if (xp >= 800) return 20
  if (xp >= 300) return 10
  if (xp >= 100) return 5
  return 1
})
// XP 进度条（%）：下一档 0~100
const xpPercent = computed(() => {
  const xp = userStore.userInfo?.total_xp ?? 0
  const thresholds = [0, 100, 300, 800, 1500, 3000, 5000]
  for (let i = 0; i < thresholds.length - 1; i++) {
    if (xp < thresholds[i + 1]) {
      const base = thresholds[i]
      const span = thresholds[i + 1] - base
      return Math.min(100, Math.round(((xp - base) / span) * 100))
    }
  }
  return 100
})
// 平均正确率颜色
const accColor = computed(() => {
  const a = Math.round(userStore.userInfo?.average_accuracy ?? 0)
  if (a >= 80) return 'var(--pixel-success)'
  if (a >= 60) return 'var(--pixel-primary)'
  return 'var(--pixel-danger)'
})

// ===== 登录 / 注册 =====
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
    // 拉取历史
    historyList.value = []
    page.value = 1
    onLoadHistory()
  } catch {
    // 错误已在拦截器
  } finally {
    loginLoading.value = false
  }
}

// 监听登录失效事件，弹出登录弹窗
function onAuthExpired(e: CustomEvent<{ message?: string }>) {
  loginMode.value = 'login'
  loginTip.value = e.detail?.message || ''
  loginShow.value = true
}

// ===== 用户资料 =====
const nicknameShow = ref(false)
const nicknameInput = ref('')

function onEditNickname() {
  nicknameInput.value = userStore.userInfo?.nickname || ''
  nicknameShow.value = true
}

async function onNicknameConfirm() {
  if (!nicknameInput.value.trim()) {
    showToast('昵称不能为空')
    return
  }
  try {
    await userStore.updateProfile({ nickname: nicknameInput.value.trim() })
    showToast('修改成功')
  } catch {
    // 错误已在拦截器
  } finally {
    // 无论成功失败都关闭弹框（避免弹框不消失）
    nicknameShow.value = false
  }
}

// 头像
const avatarShow = ref(false)
// 文件选择 input：用户自定义上传头像
const avatarFileInput = ref<HTMLInputElement | null>(null)
const avatarUploading = ref(false)
// 使用统一的像素机器人头像作为默认头像（避免引入外部图床）
// 如需更多头像选择，在 avatarActions 数组中追加 { name, value } 即可
const CUSTOM_AVATAR_FLAG = '__CUSTOM_UPLOAD__'
const avatarActions = [
  { name: '📷 从相册选择自定义头像', value: CUSTOM_AVATAR_FLAG },
  { name: '■ 默认头像（像素机器人 Zayne）', value: defaultAvatar }
]

function onAvatarClick() {
  avatarShow.value = true
}

async function onAvatarSelect(action: { name: string; value: string }) {
  // 自定义上传：弹出文件选择器
  if (action.value === CUSTOM_AVATAR_FLAG) {
    avatarShow.value = false
    if (avatarFileInput.value) {
      avatarFileInput.value.value = '' // 允许重新选同一张
      avatarFileInput.value.click()
    }
    return
  }
  // 预设头像：直接更新资料
  avatarShow.value = false
  try {
    await userStore.updateProfile({ avatar_url: action.value })
    showToast('头像已更新')
  } catch {
    // 错误已在拦截器
  }
}

// 用户在文件选择器选定图片后触发：上传并更新
async function onAvatarFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    showToast('请选择图片文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    showToast('图片过大，上限 5MB')
    return
  }
  avatarUploading.value = true
  try {
    const res = await uploadAvatar(file)
    // 后端已经保存 avatar_url 到 user 记录，这里刷新本地资料
    await userStore.fetchProfile()
    showToast('自定义头像上传成功')
  } catch {
    // 错误已在拦截器提示
  } finally {
    avatarUploading.value = false
    if (avatarFileInput.value) avatarFileInput.value.value = ''
  }
}

// ===== 退出登录 =====
function onLogout() {
  showConfirmDialog({
    title: '提示',
    message: '确定要退出登录吗？'
  })
    .then(() => {
      userStore.logout()
      historyList.value = []
      showToast('已退出登录')
    })
    .catch(() => {})
}

// ===== 闯关历史 =====
const HISTORY_COLLAPSE_LIMIT = 3  // 超过 3 条默认折叠，和首页最近历史保持一致
const historyList = ref<QuizHistoryItem[]>([])
const listLoading = ref(false)
const listFinished = ref(false)
const page = ref(1)
const pageSize = 10
const historyExpanded = ref(false)

// 折叠时只显示前 LIMIT 条；展开时显示全部
const displayHistory = computed(() => {
  if (historyExpanded.value) return historyList.value
  return historyList.value.slice(0, HISTORY_COLLAPSE_LIMIT)
})

function toggleHistoryExpand() {
  historyExpanded.value = !historyExpanded.value
}

async function onLoadHistory() {
  if (!userStore.isLogin) {
    listFinished.value = true
    return
  }
  listLoading.value = true
  try {
    const res = await getQuizHistory(page.value, pageSize)
    historyList.value = [...historyList.value, ...res.items]
    if (historyList.value.length >= res.total || res.items.length === 0) {
      listFinished.value = true
    } else {
      page.value += 1
    }
  } catch {
    listFinished.value = true
  } finally {
    listLoading.value = false
  }
}

// 点击历史项 -> 闯关详情（独立的历史详情页，不复用闯关页面）
function onHistoryClick(quizId: string) {
  router.push({ path: '/quiz-detail', query: { quizId } })
}

// 格式化日期
function formatDate(s: string): string {
  if (!s) return ''
  const d = new Date(s)
  if (isNaN(d.getTime())) return s
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const h = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  return `${m}-${day} ${h}:${min}`
}

onMounted(() => {
  window.addEventListener('auth-expired', onAuthExpired)
  if (userStore.isLogin && !userStore.userInfo) {
    userStore.fetchProfile().catch(() => {})
  }
  if (userStore.isLogin) {
    onLoadHistory()
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('auth-expired', onAuthExpired)
})
</script>

<style scoped>
/* ===== 页面容器 ===== */
.profile-page {
  background: #f8f9fb;
  min-height: 100vh;
  padding-bottom: 100px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* ===== 顶部标题栏 ===== */
.profile-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
}

.page-title {
  font-size: 20px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
}

.header-btn {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: #fff;
  border: 1px solid #e1e2e4;
  font-size: 20px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.04);
  transition: background 0.2s;
}

.header-btn:hover {
  background: #f2f4f6;
}

/* ===== 通用按钮 ===== */
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px 20px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
}

.btn:active:not(:disabled) {
  transform: scale(0.97);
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

.btn-secondary:hover {
  background: rgba(7, 193, 96, 0.06);
}

.btn-block {
  width: 100%;
}

/* ===== 未登录态 ===== */
.guest-card {
  margin: 0 16px;
  background: #fff;
  border-radius: 16px;
  padding: 24px 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.guest-art {
  width: 100%;
  height: 180px;
  border-radius: 12px;
  overflow: hidden;
  background: linear-gradient(135deg, #dee1ff 0%, #f8f9fb 100%);
  border: 1px solid #b9c3ff;
}

.guest-art img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.guest-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 64px;
}

.guest-title {
  font-size: 18px;
  font-weight: 700;
  color: #191c1e;
  margin: 4px 0 0;
}

.guest-desc {
  font-size: 14px;
  color: #6c7b6c;
  margin: 0;
  line-height: 20px;
}

.guest-btns {
  display: flex;
  gap: 12px;
  justify-content: center;
  margin-top: 8px;
}

.guest-shortcuts {
  margin: 0 16px;
  background: #fff;
  border-radius: 16px;
  border: 1px solid #e1e2e4;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.shortcut-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-bottom: 1px solid #edeef0;
  cursor: pointer;
  transition: background 0.2s;
}

.shortcut-item:last-child {
  border-bottom: none;
}

.shortcut-item:hover {
  background: #f8f9fb;
}

.shortcut-icon {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 700;
}

.icon-blue {
  background: rgba(33, 74, 226, 0.1);
  color: #214ae2;
}

.icon-green {
  background: rgba(7, 193, 96, 0.12);
  color: #005225;
}

.icon-red {
  background: rgba(186, 26, 26, 0.1);
  color: #93000a;
}

.icon-yellow {
  background: rgba(247, 190, 54, 0.15);
  color: #5c4300;
}

.shortcut-text {
  flex: 1;
  font-size: 14px;
  color: #191c1e;
  font-weight: 500;
}

.shortcut-arrow {
  font-size: 18px;
  color: #6c7b6c;
}

/* ===== 用户卡片 ===== */
.user-card {
  margin: 0 16px;
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-avatar {
  width: 64px;
  height: 64px;
  flex-shrink: 0;
  border-radius: 50%;
  overflow: hidden;
  border: 2px solid #45e17c;
  background: #f2f4f6;
  cursor: pointer;
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.user-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.user-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.user-name {
  font-size: 16px;
  font-weight: 700;
  color: #191c1e;
  line-height: 22px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-level {
  font-size: 10px;
  font-weight: 700;
  color: #503900;
  background: rgba(247, 190, 54, 0.18);
  padding: 2px 6px;
  border-radius: 8px;
  line-height: 14px;
}

.user-xp-label {
  font-size: 11px;
  color: #6c7b6c;
  font-weight: 500;
}

.xp-bar {
  width: 100%;
  height: 8px;
  background: #edeef0;
  border-radius: 4px;
  overflow: hidden;
}

.xp-bar span {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #07c160, #45e17c);
  border-radius: 4px;
  transition: width 0.3s;
}

.xp-meta {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #6c7b6c;
  font-weight: 500;
}

/* ===== 统计卡片 ===== */
.stats-card {
  margin: 0 16px;
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #e1e2e4;
  display: flex;
  align-items: stretch;
}

.stat-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 8px 4px;
}

.stat-num {
  font-size: 22px;
  font-weight: 800;
  color: #07c160;
  line-height: 28px;
}

.stat-label {
  font-size: 11px;
  color: #6c7b6c;
  margin-top: 2px;
  font-weight: 500;
}

.stat-divider {
  width: 1px;
  background: #e1e2e4;
}

/* ===== 历史记录 ===== */
.history-section {
  margin: 0 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.section-title {
  font-size: 15px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  line-height: 22px;
}

.section-icon {
  font-size: 16px;
}

.history-card {
  background: #fff;
  border-radius: 16px;
  border: 1px solid #e1e2e4;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.history-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-bottom: 1px solid #edeef0;
  cursor: pointer;
  transition: background 0.2s;
}

.history-row:last-of-type {
  border-bottom: none;
}

.history-row:hover {
  background: #f8f9fb;
}

.history-icon {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 700;
}

.hi-ok {
  background: rgba(7, 193, 96, 0.12);
  color: #005225;
}

.hi-bad {
  background: rgba(186, 26, 26, 0.1);
  color: #93000a;
}

.history-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.history-title {
  font-size: 14px;
  font-weight: 600;
  color: #191c1e;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 20px;
}

.history-meta {
  font-size: 11px;
  color: #6c7b6c;
  line-height: 14px;
}

.history-score {
  font-size: 13px;
  font-weight: 700;
  padding: 3px 8px;
  border-radius: 10px;
  flex-shrink: 0;
}

.score-pass {
  background: rgba(7, 193, 96, 0.12);
  color: #005225;
}

.score-fail {
  background: rgba(186, 26, 26, 0.1);
  color: #93000a;
}

.history-extra {
  padding: 14px 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 13px;
  color: #6c7b6c;
  border-top: 1px dashed #e1e2e4;
}

.history-loadmore {
  padding: 14px 16px;
  text-align: center;
  font-size: 13px;
  color: #07c160;
  font-weight: 500;
  border-top: 1px dashed #e1e2e4;
  cursor: pointer;
}

.history-loadmore:hover {
  background: rgba(7, 193, 96, 0.04);
}

/* ===== 折叠 / 展开按钮 ===== */
.history-toggle {
  padding: 12px 16px;
  text-align: center;
  font-size: 13px;
  color: #214ae2;
  font-weight: 600;
  border-top: 1px dashed #e1e2e4;
  cursor: pointer;
  transition: background 0.2s;
}
.history-toggle:hover {
  background: rgba(33, 74, 226, 0.04);
}

/* ===== 菜单区 ===== */
.menu-section {
  margin: 0 16px;
}

.menu-card {
  background: #fff;
  border-radius: 16px;
  border: 1px solid #e1e2e4;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.menu-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid #edeef0;
  cursor: pointer;
  transition: background 0.2s;
}

.menu-item:last-child {
  border-bottom: none;
}

.menu-item:hover {
  background: #f8f9fb;
}

.menu-item:hover .menu-arrow {
  color: #07c160;
}

.menu-item-danger .menu-text {
  color: #ba1a1a;
  font-weight: 600;
}

.menu-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.menu-icon {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  font-size: 14px;
  flex-shrink: 0;
}

.menu-text {
  font-size: 14px;
  color: #191c1e;
  font-weight: 500;
}

.menu-arrow {
  font-size: 18px;
  color: #6c7b6c;
  transition: color 0.2s;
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
  max-width: 360px;
  background: #fff;
  border-radius: 16px;
  padding: 24px 20px;
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.15);
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.modal-title {
  font-size: 17px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
  text-align: center;
  flex: 1;
}

.modal-close {
  font-size: 18px;
  color: #6c7b6c;
  cursor: pointer;
  padding: 4px 8px;
}

.modal-actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

/* ===== 表单 ===== */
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

/* ===== 头像上传遮罩 ===== */
.upload-loading-mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}
.upload-loading-box {
  background: #fff;
  border-radius: 14px;
  padding: 24px 32px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.2);
}
.upload-spinner {
  width: 36px;
  height: 36px;
  border: 3px solid #e1e2e4;
  border-top-color: #07c160;
  border-radius: 50%;
  animation: spin 0.9s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.upload-loading-text {
  font-size: 14px;
  color: #191c1e;
  font-weight: 600;
}
</style>

<!-- 注意：Vant ActionSheet 会 teleport 到 body，scoped 样式影响不到，所以用非 scoped。
     通过自定义 class .avatar-action-sheet 只影响头像弹框，避免污染全局。
     底部 padding-bottom = TabBar 高度 64px + iOS 安全区，保证选项不被导航栏挡住。 -->
<style>
.avatar-action-sheet.van-action-sheet {
  padding-bottom: calc(64px + env(safe-area-inset-bottom, 0px));
}
.avatar-action-sheet .van-action-sheet__cancel {
  margin-bottom: 0;
}
</style>
