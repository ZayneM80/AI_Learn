<template>
  <div
    :class="[
      'h-card',
      isCorrect === true ? 'h-card--ok' : '',
      isCorrect === false ? 'h-card--bad' : ''
    ]"
  >
    <!-- 头部：题号 + 对错状态 + 难度 -->
    <div class="h-head">
      <div class="h-head-left">
        <span class="h-num-label">第 {{ index + 1 }} 题</span>
        <span :class="['h-judge-chip', isCorrect === true ? 'chip-ok' : isCorrect === false ? 'chip-bad' : 'chip-na']">
          {{ isCorrect === true ? '✓ 答对了' : isCorrect === false ? '✗ 答错了' : '未作答' }}
        </span>
      </div>
      <div class="h-stars">
        <span
          v-for="n in 3"
          :key="n"
          :class="['h-star', n <= (difficultyLevel === 'hard' ? 3 : difficultyLevel === 'medium' ? 2 : 1) ? 'is-filled' : '']"
        >★</span>
      </div>
    </div>

    <!-- 题型标签 + 知识点 -->
    <div class="h-tags">
      <span class="h-tag h-tag--type">
        {{ question.type === 'single' ? '单选题' : question.type === 'multiple' ? '多选题' : '判断题' }}
      </span>
      <span v-if="question.knowledge_point" class="h-tag h-tag--kp">
        {{ question.knowledge_point }}
      </span>
    </div>

    <!-- 题干 -->
    <h2 class="h-stem">{{ question.stem }}</h2>

    <!-- 选项（只读，显示正确/错误高亮） -->
    <div class="h-options">
      <div
        v-for="opt in displayOptions"
        :key="opt.key"
        :class="[
          'h-opt',
          isAnswerKey(opt.key) ? 'is-answer' : '',
          isUserSelected(opt.key) && !isAnswerKey(opt.key) ? 'is-user-wrong' : '',
          isUserSelected(opt.key) && isAnswerKey(opt.key) ? 'is-user-correct' : ''
        ]"
      >
        <span :class="['h-opt-indicator', optIndicatorClass(opt.key)]">
          <span v-if="isAnswerKey(opt.key)" class="h-opt-answer-mark">✓</span>
          <span v-else-if="isUserSelected(opt.key)" class="h-opt-user-mark">✗</span>
          <span v-else class="h-opt-letter">{{ optionIndicatorLetter(opt.key) }}</span>
        </span>
        <span class="h-opt-text">{{ opt.text }}</span>
      </div>
    </div>

    <!-- 用户作答汇总 -->
    <div class="h-summary">
      <div class="h-summary-row">
        <span class="h-summary-label">你的答案</span>
        <span :class="['h-summary-value', isCorrect === true ? 'val-ok' : isCorrect === false ? 'val-bad' : 'val-na']">
          {{ userAnswerDisplay || '— 未作答 —' }}
        </span>
      </div>
      <div class="h-summary-row">
        <span class="h-summary-label">正确答案</span>
        <span class="h-summary-value val-ok">
          {{ answerDisplay }}
        </span>
      </div>
    </div>

    <!-- 题目解析 -->
    <div v-if="question.explanation" class="h-explain">
      <div class="h-explain-title">📖 题目解析</div>
      <div class="h-explain-text">{{ question.explanation }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { Question } from '@/api/types'

const props = defineProps<{
  question: Question
  index: number
  userSelected: string[]
  isCorrect: boolean | null
}>()

const difficultyLevel = computed(() => props.question.difficulty || 'easy')

// 判断题使用合成选项（key = 'A' 正确 / 'B' 错误，与后端 answer 字段一致）
const judgeOptions = [
  { key: 'A', text: '正确' },
  { key: 'B', text: '错误' }
]

// 判断题 key → 展示用的 letter
function optionIndicatorLetter(key: string) {
  if (props.question.type === 'judge') {
    return key === 'A' ? '✓' : key === 'B' ? '✗' : key
  }
  return key
}

const answerKeyMap: Record<string, string> = { A: '正确', B: '错误' }

const displayOptions = computed(() => {
  if (props.question.type === 'judge') return judgeOptions
  return props.question.options || []
})

function isAnswerKey(key: string): boolean {
  return props.question.answer?.includes(key) ?? false
}

function isUserSelected(key: string): boolean {
  return props.userSelected?.includes(key) ?? false
}

function optIndicatorClass(key: string) {
  if (isAnswerKey(key)) return 'indicator-answer'
  if (isUserSelected(key)) return 'indicator-user-wrong'
  return 'indicator-neutral'
}

// 判断题的答案用"正确/错误"文字展示，其他题型直接展示字母
function formatAnswerKeys(keys: string[]) {
  if (!keys || keys.length === 0) return '—'
  if (props.question.type === 'judge') {
    return keys.map((k) => answerKeyMap[k] ?? k).join('、')
  }
  return keys.join('、')
}

const userAnswerDisplay = computed(() => {
  if (!props.userSelected || props.userSelected.length === 0) return ''
  return formatAnswerKeys(props.userSelected)
})

const answerDisplay = computed(() => formatAnswerKeys(props.question.answer || []))
</script>

<style scoped>
/* ========== 只读题卡容器 ========== */
.h-card {
  background: #ffffff;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0px 8px 24px rgba(0, 0, 0, 0.04);
  border: 1px solid #e1e2e4;
  position: relative;
}
.h-card--ok {
  border-color: #45e17c;
  box-shadow: 0px 8px 24px rgba(7, 193, 96, 0.12);
}
.h-card--bad {
  border-color: #ff6b9d;
  box-shadow: 0px 8px 24px rgba(255, 107, 157, 0.12);
}

/* ========== 头部 ========== */
.h-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  flex-wrap: wrap;
  gap: 8px;
}
.h-head-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.h-num-label {
  font-size: 18px;
  font-weight: 700;
  color: #006d33;
}
.h-judge-chip {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
  font-weight: 700;
  line-height: 14px;
}
.chip-ok {
  background: rgba(7, 193, 96, 0.15);
  color: #005225;
}
.chip-bad {
  background: rgba(255, 107, 157, 0.15);
  color: #93000a;
}
.chip-na {
  background: #edeef0;
  color: #6c7b6c;
}
.h-stars {
  display: flex;
  gap: 2px;
}
.h-star {
  font-size: 16px;
  color: #bbcbba;
  transition: color 0.2s ease;
}
.h-star.is-filled {
  color: #f7be36;
}

/* ========== 标签 ========== */
.h-tags {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.h-tag {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 6px;
}
.h-tag--type {
  background: rgba(33, 74, 226, 0.1);
  color: #214ae2;
}
.h-tag--kp {
  background: #edeef0;
  color: #3d4a3d;
}

/* ========== 题干 ========== */
.h-stem {
  font-size: 17px;
  font-weight: 600;
  line-height: 1.5;
  color: #191c1e;
  margin: 0 0 20px 0;
  white-space: pre-wrap;
}

/* ========== 选项 ========== */
.h-options {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 16px;
}
.h-opt {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 16px;
  background: #f8f9fb;
  border: 2px solid #e1e2e4;
  border-radius: 12px;
  user-select: none;
  position: relative;
}
/* 正确答案项 */
.h-opt.is-answer {
  border-color: #45e17c;
  background: rgba(69, 225, 124, 0.12);
}
/* 用户选错的项 */
.h-opt.is-user-wrong {
  border-color: #ff6b9d;
  background: rgba(255, 107, 157, 0.1);
}
/* 用户选对的项（双重选中标识） */
.h-opt.is-user-correct {
  border-color: #07c160;
  background: rgba(7, 193, 96, 0.06);
  box-shadow: 0 0 0 2px rgba(7, 193, 96, 0.25) inset;
}

.h-opt-indicator {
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
.h-opt-indicator.indicator-answer {
  border-color: #45e17c;
  background: #45e17c;
  color: #fff;
}
.h-opt-indicator.indicator-user-wrong {
  border-color: #ff6b9d;
  background: #ff6b9d;
  color: #fff;
}
.h-opt-indicator.indicator-neutral {
  background: #fff;
}
.h-opt-answer-mark,
.h-opt-user-mark {
  color: #ffffff;
  font-size: 14px;
  font-weight: 700;
  line-height: 1;
}
.h-opt-letter {
  font-size: 13px;
  font-weight: 600;
  color: #3d4a3d;
  line-height: 1;
}

.h-opt-text {
  flex: 1;
  font-size: 15px;
  line-height: 22px;
  word-break: break-all;
  color: #191c1e;
}
.h-opt.is-answer .h-opt-text { color: #005225; font-weight: 600; }
.h-opt.is-user-wrong .h-opt-text { color: #93000a; font-weight: 600; }

/* ========== 答案汇总 ========== */
.h-summary {
  background: #f8f9fb;
  border-radius: 12px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 16px;
}
.h-summary-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  line-height: 20px;
}
.h-summary-label {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;
  color: #fff;
  background: #3d4a3d;
  padding: 3px 10px;
  border-radius: 6px;
  min-width: 62px;
  text-align: center;
}
.h-summary-value {
  flex: 1;
  font-weight: 700;
  font-size: 15px;
  word-break: break-all;
}
.val-ok { color: #005225; }
.val-bad { color: #93000a; }
.val-na { color: #6c7b6c; }

/* ========== 解析 ========== */
.h-explain {
  padding: 14px 16px;
  background: #f2f4f6;
  border-radius: 12px;
  border-left: 4px solid #07c160;
}
.h-explain-title {
  font-size: 14px;
  font-weight: 700;
  color: #006d33;
  margin-bottom: 8px;
}
.h-explain-text {
  font-size: 14px;
  line-height: 24px;
  color: #3d4a3d;
  white-space: pre-wrap;
}
</style>
