<template>
  <div
    :class="[
      'q-card',
      submitted && isCorrect ? 'q-card--ok' : '',
      submitted && !isCorrect ? 'q-card--bad' : ''
    ]"
  >
    <!-- 头部：题号 + 难度星星 -->
    <div class="q-head">
      <div class="q-head-left">
        <span class="q-num-label">第 {{ index + 1 }} 题</span>
      </div>
      <div class="q-stars">
        <span
          v-for="n in 3"
          :key="n"
          :class="['q-star', n <= (question.difficulty === 'hard' ? 3 : question.difficulty === 'medium' ? 2 : 1) ? 'is-filled' : '']"
        >★</span>
      </div>
    </div>

    <!-- 题型标签 + 知识点 -->
    <div class="q-tags">
      <span class="q-tag q-tag--type">
        {{ question.type === 'single' ? '单选题' : question.type === 'multiple' ? '多选题' : '判断题' }}
      </span>
      <span v-if="question.knowledge_point" class="q-tag q-tag--kp">
        {{ question.knowledge_point }}
      </span>
    </div>

    <!-- 题干 -->
    <h2 class="q-stem">{{ question.stem }}</h2>

    <!-- 单选题选项 -->
    <div v-if="question.type === 'single'" class="q-options">
      <div
        v-for="opt in question.options"
        :key="opt.key"
        :class="[
          'q-opt',
          singleValue === opt.key ? 'is-selected' : '',
          submitted && isAnswerKey(opt.key) ? 'is-answer' : '',
          submitted && singleValue === opt.key && !isAnswerKey(opt.key) ? 'is-wrong' : ''
        ]"
        @click="onSelectSingle(opt.key)"
      >
        <span :class="['q-opt-indicator', singleValue === opt.key ? 'active' : '']">
          <span v-if="singleValue === opt.key" class="q-opt-check">✓</span>
          <span v-else class="q-opt-letter">{{ opt.key }}</span>
        </span>
        <span class="q-opt-text">{{ opt.text }}</span>
      </div>
    </div>

    <!-- 多选题选项 -->
    <div v-else-if="question.type === 'multiple'" class="q-options">
      <div
        v-for="opt in question.options"
        :key="opt.key"
        :class="[
          'q-opt',
          multipleValue.includes(opt.key) ? 'is-selected' : '',
          submitted && isAnswerKey(opt.key) ? 'is-answer' : '',
          submitted && multipleValue.includes(opt.key) && !isAnswerKey(opt.key) ? 'is-wrong' : ''
        ]"
        @click="toggleOption(opt.key)"
      >
        <span :class="['q-opt-indicator', multipleValue.includes(opt.key) ? 'active' : '']">
          <span v-if="multipleValue.includes(opt.key)" class="q-opt-check">✓</span>
          <span v-else class="q-opt-letter">{{ opt.key }}</span>
        </span>
        <span class="q-opt-text">{{ opt.text }}</span>
      </div>
    </div>

    <!-- 判断题选项 -->
    <div v-else class="q-options">
      <div
        v-for="opt in judgeOptions"
        :key="opt.key"
        :class="[
          'q-opt',
          singleValue === opt.key ? 'is-selected' : '',
          submitted && isAnswerKey(opt.key) ? 'is-answer' : '',
          submitted && singleValue === opt.key && !isAnswerKey(opt.key) ? 'is-wrong' : ''
        ]"
        @click="onSelectSingle(opt.key)"
      >
        <span :class="['q-opt-indicator', singleValue === opt.key ? 'active' : '']">
          <span v-if="singleValue === opt.key" class="q-opt-check">✓</span>
          <span v-else class="q-opt-letter">{{ opt.key === 'T' ? '✓' : '✗' }}</span>
        </span>
        <span class="q-opt-text">{{ opt.text }}</span>
      </div>
    </div>

    <!-- 答题结果反馈 -->
    <div v-if="submitted" class="q-result">
      <div :class="['q-judge', isCorrect ? 'q-judge--ok' : 'q-judge--bad']">
        <span class="q-judge-icon">{{ isCorrect ? '✓' : '✗' }}</span>
        <span class="q-judge-msg">{{ isCorrect ? '回答正确，继续加油！' : '回答错误，再接再厉' }}</span>
      </div>
      <div class="q-answer-row">
        <span class="q-answer-label">正确答案</span>
        <span class="q-answer-text">{{ answerDisplay }}</span>
      </div>
      <div v-if="question.explanation" class="q-explain">
        <div class="q-explain-title">📖 题目解析</div>
        <div class="q-explain-text">{{ question.explanation }}</div>
      </div>
      <div class="q-result-actions">
        <button
          v-if="hasNext"
          class="q-next-btn"
          @click="emit('next')"
        >
          下一题 ›
        </button>
        <button
          v-else
          class="q-next-btn q-next-btn--finish"
          @click="emit('finish')"
        >
          完成闯关 🎉
        </button>
      </div>
    </div>

    <!-- 提交按钮 -->
    <div v-if="!submitted" class="q-actions">
      <button
        class="q-submit-btn"
        :disabled="!hasSelection"
        @click="onSubmit"
      >
        确认作答
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { Question } from '@/api/types'

const props = withDefaults(defineProps<{
  question: Question
  index: number
  submitted?: boolean
  isCorrect?: boolean
  hasNext: boolean
}>(), {
  submitted: false,
  isCorrect: false
})

const emit = defineEmits<{
  (e: 'submit', selected: string[]): void
  (e: 'next'): void
  (e: 'finish'): void
}>()

// 单选值
const singleValue = ref<string>('')
// 多选值
const multipleValue = ref<string[]>([])

// 判断题选项（注意：key 必须和后端 answer 字段一致，后端使用 A/B 表示正确/错误）
const judgeOptions = [
  { key: 'A', text: '正确' },
  { key: 'B', text: '错误' }
]

// 正确答案的展示文字：判断题用「正确 / 错误」，其他题型展示字母并用、连接
const answerDisplay = computed(() => {
  const keys = props.question.answer || []
  if (props.question.type === 'judge') {
    const map: Record<string, string> = { A: '正确', B: '错误' }
    return keys.map((k) => map[k] ?? k).join('、') || '—'
  }
  return keys.join('、') || '—'
})

// ===== 题型标签（英文像素字体显示） =====
const typeLabel = computed(() => {
  const map: Record<string, string> = {
    single: 'SINGLE',
    multiple: 'MULTIPLE',
    judge: 'JUDGE'
  }
  return map[props.question.type] || props.question.type.toUpperCase()
})

// 难度文案
const difficultyText = computed(() => {
  const map = { easy: '简单', medium: '中等', hard: '困难' }
  return map[props.question.difficulty] || props.question.difficulty
})

// 难度条宽度（像素血条风格）
const difficultyWidth = computed(() => {
  const map: Record<string, string> = { easy: '33%', medium: '66%', hard: '100%' }
  return map[props.question.difficulty] || '50%'
})

// 难度对应 chip 样式类
const difficultyChipClass = computed(() => {
  const map: Record<string, string> = {
    easy: 'pixel-chip--success',
    medium: 'pixel-chip--warning',
    hard: 'pixel-chip--danger'
  }
  return map[props.question.difficulty] || ''
})

// 是否已选择
const hasSelection = computed(() => {
  if (props.question.type === 'multiple') {
    return multipleValue.value.length > 0
  }
  return !!singleValue.value
})

// 判断某个 key 是否是正确答案之一
function isAnswerKey(key: string): boolean {
  return props.question.answer?.includes(key) ?? false
}

// 多选项切换
function toggleOption(key: string) {
  if (props.submitted) return
  if (multipleValue.value.includes(key)) {
    multipleValue.value = multipleValue.value.filter((k) => k !== key)
  } else {
    multipleValue.value = [...multipleValue.value, key]
  }
}

// 单选/判断题选项选择
function onSelectSingle(key: string) {
  if (props.submitted) return
  singleValue.value = key
}

// 提交本题
function onSubmit() {
  let selected: string[]
  if (props.question.type === 'multiple') {
    selected = [...multipleValue.value]
  } else {
    selected = singleValue.value ? [singleValue.value] : []
  }
  if (selected.length === 0) return
  emit('submit', selected)
}

// 暴露方法供父组件重置状态
function reset() {
  singleValue.value = ''
  multipleValue.value = []
}

defineExpose({ reset })
</script>

<style scoped>
/* ========== 题卡容器：现代简约风格 ========== */
.q-card {
  background: #ffffff;
  border-radius: 16px;
  padding: 20px;
  margin: 16px 0;
  box-shadow: 0px 8px 24px rgba(0, 0, 0, 0.04);
  border: 1px solid #e1e2e4;
  position: relative;
  transition: border-color 0.3s ease, box-shadow 0.3s ease;
}

.q-card--ok {
  border-color: #45e17c;
  box-shadow: 0px 8px 24px rgba(7, 193, 96, 0.12);
}

.q-card--bad {
  border-color: #ff6b9d;
  box-shadow: 0px 8px 24px rgba(255, 107, 157, 0.12);
}

/* ========== 头部：题号 + 难度星星 ========== */
.q-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.q-num-label {
  font-size: 18px;
  font-weight: 700;
  color: #006d33;
}

.q-stars {
  display: flex;
  gap: 2px;
}

.q-star {
  font-size: 16px;
  color: #bbcbba;
  transition: color 0.2s ease;
}

.q-star.is-filled {
  color: #f7be36;
}

/* ========== 题型标签 ========== */
.q-tags {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.q-tag {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 6px;
  letter-spacing: 0.02em;
}

.q-tag--type {
  background: rgba(33, 74, 226, 0.1);
  color: #214ae2;
}

.q-tag--kp {
  background: #edeef0;
  color: #3d4a3d;
}

/* ========== 题干 ========== */
.q-stem {
  font-size: 17px;
  font-weight: 600;
  line-height: 1.5;
  color: #191c1e;
  margin: 0 0 20px 0;
  white-space: pre-wrap;
}

/* ========== 选项列表 ========== */
.q-options {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.q-opt {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: #f8f9fb;
  border: 2px solid #e1e2e4;
  border-radius: 12px;
  cursor: pointer;
  user-select: none;
  transition: all 0.2s ease;
}

.q-opt:hover {
  border-color: #07c160;
  background: rgba(7, 193, 96, 0.04);
}

.q-opt:active {
  transform: scale(0.98);
}

/* 选中态 */
.q-opt.is-selected {
  border-color: #07c160;
  background: rgba(7, 193, 96, 0.06);
  box-shadow: 0 2px 8px rgba(7, 193, 96, 0.1);
}

/* 正确答案（提交后） */
.q-opt.is-answer {
  border-color: #45e17c;
  background: rgba(69, 225, 124, 0.12);
}

/* 选错的项 */
.q-opt.is-wrong {
  border-color: #ff6b9d;
  background: rgba(255, 107, 157, 0.1);
}

/* 选项左侧指示器（圆形/方形徽章） */
.q-opt-indicator {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 2px solid #bbcbba;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
}

.q-opt-indicator.active {
  border-color: #07c160;
  background: #07c160;
}

.q-opt-check {
  color: #ffffff;
  font-size: 14px;
  font-weight: 700;
  line-height: 1;
}

.q-opt-letter {
  font-size: 13px;
  font-weight: 600;
  color: #3d4a3d;
  line-height: 1;
}

.q-opt-indicator.active .q-opt-letter {
  display: none;
}

/* 选中态下文字颜色加粗 */
.q-opt.is-selected .q-opt-text {
  color: #00471f;
  font-weight: 600;
}

.q-opt.is-answer .q-opt-text {
  color: #005225;
  font-weight: 600;
}

.q-opt.is-wrong .q-opt-text {
  color: #93000a;
}

.q-opt-text {
  flex: 1;
  font-size: 15px;
  line-height: 22px;
  color: #191c1e;
  word-break: break-all;
  transition: color 0.2s ease;
}

/* 选中态下指示器变为方形（多选）或圆形（单选） */
.q-options .q-opt-indicator {
  border-radius: 50%;
}

/* ========== 答题结果反馈 ========== */
.q-result {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px dashed #bbcbba;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.q-judge {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 12px;
  border: 2px solid;
}

.q-judge--ok {
  background: rgba(7, 193, 96, 0.08);
  border-color: #45e17c;
  color: #005225;
}

.q-judge--bad {
  background: rgba(255, 107, 157, 0.08);
  border-color: #ff6b9d;
  color: #93000a;
}

.q-judge-icon {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #ffffff;
  border: 2px solid currentColor;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
}

.q-judge-msg {
  font-size: 15px;
  font-weight: 500;
  line-height: 22px;
}

.q-answer-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  line-height: 22px;
  color: #3d4a3d;
}

.q-answer-label {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;
  color: #ffffff;
  background: #07c160;
  padding: 3px 10px;
  border-radius: 6px;
}

.q-answer-text {
  font-size: 15px;
  font-weight: 600;
  color: #006d33;
}

.q-explain {
  padding: 14px 16px;
  background: #f2f4f6;
  border-radius: 12px;
  border-left: 4px solid #07c160;
}

.q-explain-title {
  font-size: 14px;
  font-weight: 700;
  color: #006d33;
  margin-bottom: 8px;
}

.q-explain-text {
  font-size: 14px;
  line-height: 24px;
  color: #3d4a3d;
  white-space: pre-wrap;
}

/* ========== 提交按钮 ========== */
.q-actions {
  margin-top: 24px;
}

.q-submit-btn {
  width: 100%;
  padding: 14px 20px;
  font-size: 16px;
  font-weight: 600;
  color: #ffffff;
  background: #07c160;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 4px 12px rgba(7, 193, 96, 0.3);
}

.q-submit-btn:hover:not(:disabled) {
  background: #06ad56;
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(7, 193, 96, 0.35);
}

.q-submit-btn:active:not(:disabled) {
  transform: scale(0.98);
  box-shadow: 0 2px 8px rgba(7, 193, 96, 0.25);
}

.q-submit-btn:disabled {
  background: #edeef0;
  color: #6c7b6c;
  cursor: not-allowed;
  box-shadow: none;
}

/* ========== 结果区导航按钮 ========== */
.q-result-actions {
  margin-top: 8px;
  display: flex;
  gap: 10px;
}

.q-next-btn {
  flex: 1;
  padding: 14px 20px;
  font-size: 16px;
  font-weight: 700;
  color: #ffffff;
  background: #07c160;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 4px 12px rgba(7, 193, 96, 0.3);
}

.q-next-btn:hover {
  background: #06ad56;
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(7, 193, 96, 0.35);
}

.q-next-btn:active {
  transform: scale(0.98);
}

.q-next-btn--finish {
  background: linear-gradient(135deg, #f7be36 0%, #ff8c42 100%);
  box-shadow: 0 4px 12px rgba(247, 190, 54, 0.35);
}

.q-next-btn--finish:hover {
  background: linear-gradient(135deg, #f5b324 0%, #ff7a2a 100%);
}
</style>