import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { QuizData, AnswerRecord } from '@/api/types'

// 闯关转场状态：在 Index -> Quiz -> Report 之间传递数据
// 避免复杂对象走 route query
export const useQuizStore = defineStore('quiz', () => {
  // 当前正在闯关的题目数据
  const quizData = ref<QuizData | null>(null)
  // 当前闯关的作答记录
  const answerRecords = ref<AnswerRecord[]>([])

  function setQuiz(data: QuizData) {
    quizData.value = data
    answerRecords.value = []
  }

  function setAnswers(records: AnswerRecord[]) {
    answerRecords.value = records
  }

  function clear() {
    quizData.value = null
    answerRecords.value = []
  }

  return {
    quizData,
    answerRecords,
    setQuiz,
    setAnswers,
    clear
  }
})
