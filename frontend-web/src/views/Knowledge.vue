<template>
  <div class="kb-page">
    <!-- 顶部导航栏 -->
    <header class="kb-header">
      <button class="kb-nav-btn" @click="$router.push('/profile')">
        <span class="kb-nav-icon">‹</span>
      </button>
      <h1 class="kb-header-title">知识库</h1>
      <button class="kb-nav-btn kb-nav-btn--right">
        <span class="kb-nav-icon">⚙</span>
      </button>
    </header>

    <!-- 主内容区 -->
    <main class="kb-main">
      <!-- 上传区 -->
      <section class="kb-upload-section">
        <div class="kb-upload-zone" @click="triggerFilePicker">
          <div class="kb-upload-icon-wrap">
            <span class="kb-upload-icon">☁</span>
          </div>
          <h2 class="kb-upload-title">上传文档</h2>
          <p class="kb-upload-desc">点击选择文件 → AI 自动分块向量化</p>
          <div class="kb-format-tags">
            <span class="kb-format-tag">PDF</span>
            <span class="kb-format-tag">DOCX</span>
            <span class="kb-format-tag">TXT</span>
            <span class="kb-format-tag">MD</span>
          </div>
          <p class="kb-upload-limit">单文件 ≤ 10MB · 每人 ≤ 10 篇</p>

          <!-- 隐藏的原生 file input -->
          <input
            ref="fileInputRef"
            type="file"
            accept=".pdf,.docx,.txt,.md"
            style="display:none;"
            @change="onNativeFileChange"
          />
        </div>

        <!-- 上传进度状态 -->
        <div v-if="uploading" class="kb-uploading">
          <div class="kb-uploading-header">
            <div class="kb-uploading-info">
              <van-loading size="16px" color="#214ae2" />
              <span class="kb-uploading-text">正在上传 · 分块 · 向量化...</span>
            </div>
          </div>
          <div class="kb-progress-bar">
            <div class="kb-progress-fill">
              <div class="kb-progress-stripes"></div>
            </div>
          </div>
        </div>

        <!-- Vant uploader 兜底（保留组件供移动端调用） -->
        <van-uploader
          v-show="false"
          v-model="fileList"
          :after-read="onAfterRead"
          :max-count="1"
          accept=".pdf,.docx,.txt,.md"
          :disabled="uploading"
        />
      </section>

      <!-- 文档列表 -->
      <section class="kb-list-section">
        <div class="kb-list-header">
          <h3 class="kb-list-title">
            <span class="kb-list-title-icon">📁</span>
            已上传文档
          </h3>
          <button
            v-if="documents.length"
            class="kb-refresh-btn"
            @click="loadDocuments"
          >
            ↻ 刷新
          </button>
        </div>

        <!-- 空状态 -->
        <div v-if="!documents.length && !listLoading" class="kb-empty">
          <div class="kb-empty-card">
            <img
              v-if="emptyImgUrl"
              :src="emptyImgUrl"
              alt="empty"
              class="kb-empty-img"
              @error="emptyImgUrl = ''"
            />
            <div v-else class="kb-empty-icon">📄</div>
            <div class="kb-empty-text">还没有上传文档</div>
            <div class="kb-empty-hint">点击上方区域上传你的第一份文档</div>
          </div>
        </div>

        <!-- 加载中 -->
        <div v-if="listLoading" class="kb-list-loading">
          <van-loading size="20px" color="#07c160" />
          <span class="kb-list-loading-text">加载中...</span>
        </div>

        <!-- 文档卡片列表 -->
        <div v-if="documents.length" class="kb-doc-list">
          <div
            v-for="doc in documents"
            :key="doc.doc_id"
            :class="['kb-doc-card', doc.status === 'processing' ? 'kb-doc-card--processing' : '']"
          >
            <div class="kb-doc-row1">
              <div :class="['kb-doc-icon', doc.file_type && doc.file_type.toLowerCase().includes('pdf') ? 'kb-doc-icon--pdf' : doc.file_type && doc.file_type.toLowerCase().includes('doc') ? 'kb-doc-icon--doc' : doc.file_type && doc.file_type.toLowerCase().includes('md') ? 'kb-doc-icon--md' : 'kb-doc-icon--txt']">
                {{ fileTypeIcon(doc.file_type) }}
              </div>
              <div class="kb-doc-info">
                <h4 class="kb-doc-name">{{ doc.file_name }}</h4>
                <div class="kb-doc-meta">
                  <span v-if="doc.status === 'ready'" class="kb-doc-status kb-doc-status--ready">
                    <span class="kb-doc-status-dot"></span> 就绪
                  </span>
                  <span v-else-if="doc.status === 'processing'" class="kb-doc-status kb-doc-status--processing">
                    <van-loading size="12px" color="#214ae2" /> 处理中
                  </span>
                  <span v-else-if="doc.status === 'failed'" class="kb-doc-status kb-doc-status--failed">
                    <span class="kb-doc-status-dot"></span> 失败
                  </span>
                  <span v-else class="kb-doc-status kb-doc-status--ready">
                    <span class="kb-doc-status-dot"></span> {{ statusText(doc.status) }}
                  </span>
                  <span class="kb-doc-sep">·</span>
                  <span class="kb-doc-chunk">{{ doc.chunk_count }} 分块</span>
                </div>
              </div>
            </div>
            <div class="kb-doc-row2">
              <button
                v-if="doc.status === 'processing'"
                class="kb-btn kb-btn--secondary"
                @click="onRefresh"
              >
                ↻ 刷新
              </button>
              <button
                class="kb-btn kb-btn--danger"
                @click="onDelete(doc.doc_id)"
              >
                ✕ 删除
              </button>
              <button
                v-if="doc.status === 'ready'"
                class="kb-btn kb-btn--primary"
                @click="$router.push({ path: '/quiz', query: { docId: doc.doc_id } })"
              >
                ▶ 出题
              </button>
            </div>
          </div>
        </div>
      </section>
    </main>

    <div class="kb-safe-bottom"></div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { showConfirmDialog, showToast, type UploaderFileListItem } from 'vant'
import { useUserStore } from '@/stores/user'
import { deleteDocument, listDocuments, uploadDocument } from '@/api'
import type { KbDocument } from '@/api/types'

const userStore = useUserStore()
const documents = ref<KbDocument[]>([])
const fileList = ref<UploaderFileListItem[]>([])
const uploading = ref(false)
const listLoading = ref(false)

// ===== 空状态像素图 =====
const EMPTY_PROMPT = encodeURIComponent(
  '8-bit pixel art, empty treasure chest with question mark, retro game item, deep indigo background, neon purple highlight, sprite, limited NES palette'
)
const emptyImgUrl = ref(
  `https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=${EMPTY_PROMPT}&image_size=square_hd`
)

// ===== 原生 file input 引用 + 触发 =====
const fileInputRef = ref<HTMLInputElement | null>(null)
function triggerFilePicker() {
  if (uploading.value) return
  fileInputRef.value?.click()
}
function onNativeFileChange(e: Event) {
  const target = e.target as HTMLInputElement
  const file = target.files?.[0]
  if (file) handleFile(file)
  // 重置 value 使同一文件再次选择能触发 change
  target.value = ''
}

// 加载文档列表
async function loadDocuments() {
  listLoading.value = true
  try {
    const list = await listDocuments()
    documents.value = list || []
  } catch {
    // 错误已在拦截器
  } finally {
    listLoading.value = false
  }
}

// 上传核心：处理单个 File（从原生 input 或 vant uploader 调用）
async function handleFile(file: File) {
  if (!file) return
  if (!userStore.isLogin) {
    showToast('请先登录后再上传文档')
    fileList.value = []
    return
  }
  uploading.value = true
  try {
    await uploadDocument(file)
    showToast('上传成功，正在处理')
    fileList.value = []
    await loadDocuments()
  } catch {
    fileList.value = []
  } finally {
    uploading.value = false
  }
}

// Vant uploader after-read 兼容（兜底）
async function onAfterRead(item: UploaderFileListItem | UploaderFileListItem[]) {
  const fileObj = Array.isArray(item) ? item[0] : item
  const raw = fileObj?.file
  const file: File | undefined = Array.isArray(raw) ? raw[0] : raw
  if (file) handleFile(file)
}

// 删除文档
function onDelete(docId: string) {
  showConfirmDialog({
    title: '提示',
    message: '确定删除该文档吗？关联的向量数据也会删除'
  })
    .then(async () => {
      try {
        await deleteDocument(docId)
        showToast('删除成功')
        await loadDocuments()
      } catch {
        // 错误已在拦截器
      }
    })
    .catch(() => {})
}

// 刷新
function onRefresh() {
  loadDocuments()
}

// 文件类型芯片文字（短名）
function fileTypeIcon(type: string): string {
  if (!type) return 'DOC'
  const t = type.toLowerCase()
  if (t.includes('pdf')) return 'PDF'
  if (t.includes('doc')) return 'DOC'
  if (t.includes('txt')) return 'TXT'
  if (t.includes('md')) return 'MD'
  return 'DOC'
}

// 状态 chip 样式类
function statusChipClass(status: string): string {
  const map: Record<string, string> = {
    processing: 'pixel-chip--warning',
    ready: 'pixel-chip--success',
    failed: 'pixel-chip--danger'
  }
  return map[status] || ''
}

// 保留 statusType 避免 Vant 组件引用报错（实际已不再使用）
// @ts-ignore - 兼容保留
// eslint-disable-next-line @typescript-eslint/no-unused-vars
function _statusType(status: string): 'default' | 'warning' | 'success' | 'danger' {
  const map = { processing: 'warning', ready: 'success', failed: 'danger' } as const
  return map[status as keyof typeof map] || 'default'
}

// 状态文案
function statusText(status: string): string {
  const map: Record<string, string> = {
    processing: '处理中',
    ready: '就绪',
    failed: '失败'
  }
  return map[status] || status
}

// 格式化文件大小
function formatSize(size: number): string {
  if (!size) return '0B'
  if (size < 1024) return `${size}B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)}KB`
  return `${(size / 1024 / 1024).toFixed(2)}MB`
}

onMounted(() => {
  if (!userStore.isLogin) {
    showToast('请先登录')
    return
  }
  loadDocuments()
})
</script>

<style scoped>
/* ========== 页面容器 ========== */
.kb-page {
  background: #f8f9fb;
  min-height: 100vh;
  padding-bottom: 80px;
}

/* ========== 顶部导航栏 ========== */
.kb-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 50;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 16px;
  height: 56px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid #e1e2e4;
}

.kb-nav-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #ffffff;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  transition: background 0.2s;
  color: #3d4a3d;
}

.kb-nav-btn:hover {
  background: #edeef0;
}

.kb-nav-btn--right {
  margin-left: auto;
}

.kb-nav-icon {
  font-size: 22px;
  font-weight: 300;
  line-height: 1;
}

.kb-header-title {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  font-size: 18px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
}

/* ========== 主内容区 ========== */
.kb-main {
  padding: 72px 16px 32px;
  max-width: 480px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* ========== 上传区 ========== */
.kb-upload-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.kb-upload-zone {
  background: #ffffff;
  border: 2px dashed #07c160;
  border-radius: 16px;
  padding: 28px 20px;
  text-align: center;
  cursor: pointer;
  transition: transform 0.2s, background 0.2s, border-color 0.2s;
}

.kb-upload-zone:hover {
  background: rgba(7, 193, 96, 0.04);
  border-color: #06ad56;
}

.kb-upload-zone:active {
  transform: scale(0.98);
}

.kb-upload-icon-wrap {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: rgba(7, 193, 96, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 12px;
}

.kb-upload-icon {
  font-size: 28px;
  color: #07c160;
}

.kb-upload-title {
  font-size: 16px;
  font-weight: 700;
  color: #191c1e;
  margin: 0 0 4px;
}

.kb-upload-desc {
  font-size: 13px;
  color: #6c7b6c;
  margin: 0 0 12px;
}

.kb-format-tags {
  display: flex;
  justify-content: center;
  gap: 6px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.kb-format-tag {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 6px;
  background: #edeef0;
  color: #3d4a3d;
  letter-spacing: 0.03em;
}

.kb-upload-limit {
  font-size: 11px;
  color: #6c7b6c;
  margin: 0;
}

/* ========== 上传进度 ========== */
.kb-uploading {
  background: #ffffff;
  border-radius: 12px;
  padding: 14px 16px;
  border: 1px solid #e1e2e4;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.04);
}

.kb-uploading-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.kb-uploading-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.kb-uploading-text {
  font-size: 13px;
  font-weight: 600;
  color: #191c1e;
}

.kb-progress-bar {
  width: 100%;
  height: 8px;
  background: #e1e2e4;
  border-radius: 4px;
  overflow: hidden;
}

.kb-progress-fill {
  height: 100%;
  width: 65%;
  background: linear-gradient(90deg, #214ae2, #4365fb);
  border-radius: 4px;
  position: relative;
  overflow: hidden;
}

.kb-progress-stripes {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image: linear-gradient(
    45deg,
    rgba(255, 255, 255, 0.2) 25%,
    transparent 25%,
    transparent 50%,
    rgba(255, 255, 255, 0.2) 50%,
    rgba(255, 255, 255, 0.2) 75%,
    transparent 75%,
    transparent
  );
  background-size: 16px 16px;
  animation: kb-progress-stripes 1s linear infinite;
}

@keyframes kb-progress-stripes {
  from { background-position: 16px 0; }
  to { background-position: 0 0; }
}

/* ========== 文档列表区 ========== */
.kb-list-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.kb-list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.kb-list-title {
  font-size: 17px;
  font-weight: 700;
  color: #191c1e;
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
}

.kb-list-title-icon {
  font-size: 18px;
}

.kb-refresh-btn {
  font-size: 12px;
  font-weight: 600;
  color: #214ae2;
  background: rgba(33, 74, 226, 0.08);
  border: none;
  border-radius: 8px;
  padding: 6px 12px;
  cursor: pointer;
  transition: background 0.2s;
}

.kb-refresh-btn:hover {
  background: rgba(33, 74, 226, 0.15);
}

/* ========== 空状态 ========== */
.kb-empty {
  margin-top: 8px;
}

.kb-empty-card {
  background: #ffffff;
  border-radius: 16px;
  padding: 32px 20px;
  text-align: center;
  border: 1px solid #e1e2e4;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.04);
}

.kb-empty-img {
  width: 100px;
  height: 100px;
  object-fit: cover;
  margin: 0 auto 12px;
  display: block;
  border-radius: 12px;
}

.kb-empty-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.kb-empty-text {
  font-size: 15px;
  font-weight: 600;
  color: #3d4a3d;
  margin-bottom: 4px;
}

.kb-empty-hint {
  font-size: 13px;
  color: #6c7b6c;
}

/* ========== 列表加载中 ========== */
.kb-list-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 24px;
  background: #ffffff;
  border-radius: 12px;
  border: 1px solid #e1e2e4;
}

.kb-list-loading-text {
  font-size: 14px;
  color: #6c7b6c;
}

/* ========== 文档卡片列表 ========== */
.kb-doc-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.kb-doc-card {
  background: #ffffff;
  border-radius: 16px;
  padding: 16px;
  border: 1px solid #e1e2e4;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.04);
  transition: opacity 0.2s;
}

.kb-doc-card--processing {
  opacity: 0.85;
}

.kb-doc-row1 {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

/* 文件类型图标 */
.kb-doc-icon {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
}

.kb-doc-icon--pdf {
  background: #ffdad6;
  color: #93000a;
}

.kb-doc-icon--doc {
  background: #dee1ff;
  color: #0033c2;
}

.kb-doc-icon--md {
  background: #ffdea0;
  color: #5c4300;
}

.kb-doc-icon--txt {
  background: #edeef0;
  color: #3d4a3d;
}

.kb-doc-info {
  flex: 1;
  min-width: 0;
}

.kb-doc-name {
  font-size: 15px;
  font-weight: 700;
  color: #191c1e;
  margin: 0 0 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kb-doc-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #6c7b6c;
}

.kb-doc-status {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 500;
}

.kb-doc-status--ready {
  color: #006d33;
}

.kb-doc-status--processing {
  color: #214ae2;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.kb-doc-status--failed {
  color: #ba1a1a;
}

.kb-doc-status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.kb-doc-sep {
  color: #bbcbba;
}

.kb-doc-chunk {
  color: #6c7b6c;
}

/* 操作按钮行 */
.kb-doc-row2 {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #edeef0;
}

.kb-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 600;
  padding: 7px 14px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.kb-btn:active {
  transform: scale(0.96);
}

.kb-btn--primary {
  background: #07c160;
  color: #ffffff;
  margin-left: auto;
}

.kb-btn--primary:hover {
  background: #06ad56;
}

.kb-btn--secondary {
  background: #edeef0;
  color: #3d4a3d;
}

.kb-btn--secondary:hover {
  background: #e1e2e4;
}

.kb-btn--danger {
  background: #ffffff;
  color: #ba1a1a;
  border: 1px solid #ffdad6;
}

.kb-btn--danger:hover {
  background: #ffdad6;
}

/* 安全区 */
.kb-safe-bottom {
  height: 32px;
}
</style>
