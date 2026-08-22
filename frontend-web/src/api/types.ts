// 题目选项
export type QuestionOption = {
  key: string
  text: string
}

// 题目类型：单选 / 多选 / 判断
export type QuestionType = 'single' | 'multiple' | 'judge'

// 题目难度
export type QuestionDifficulty = 'easy' | 'medium' | 'hard'

// 题目
export type Question = {
  id: string
  type: QuestionType
  stem: string
  options: QuestionOption[]
  answer: string[]
  explanation: string
  knowledge_point: string
  difficulty: QuestionDifficulty
}

// 一次闯关的题目数据
export type QuizData = {
  quiz_id: string
  title: string
  summary: string
  questions: Question[]
}

// 用户对某题的作答记录
export type AnswerRecord = {
  question_id: string
  selected_answers: string[]
  is_correct: boolean
  duration_ms: number
}

// 学习报告
export type ReportData = {
  accuracy: number
  mastered_points: string[]
  weak_points: string[]
  three_line_summary: string[]
  advice: string[]
  share_quote: string
}

// 用户简要信息
export type UserBrief = {
  id: number
  nickname: string
  avatar_url: string
  total_xp: number
}

// 用户资料（含统计）
export type UserProfile = UserBrief & {
  quiz_count: number
  correct_count: number
  average_accuracy: number
}

// 闯关历史列表项
export type QuizHistoryItem = {
  quiz_id: string
  title: string
  accuracy: number
  question_count: number
  created_at: string
}

// 闯关历史列表响应
export type QuizHistoryList = {
  items: QuizHistoryItem[]
  total: number
  page: number
  page_size: number
}

// 闯关详情
export type QuizDetail = {
  quiz_id: string
  title: string
  summary: string
  user_input: string
  questions: Question[]
  answer_records: AnswerRecord[]
  report: ReportData | null
  created_at: string
}

// 异步生成任务状态
export type QuizTaskStatus = {
  task_id: string
  status: 'pending' | 'running' | 'completed' | 'failed'
  result: QuizData | null
  error_message: string | null
}

// 知识库文档
export type KbDocument = {
  id: number
  doc_id: string
  user_id: number
  file_name: string
  file_type: string
  file_size: number
  status: 'processing' | 'ready' | 'failed'
  chunk_count: number
  error_message: string | null
  created_at: string
  updated_at: string
}

// 登录 / 注册返回
export type LoginResult = {
  token: string
  user: UserBrief
}

// 出题请求参数
export type QuizGenerateParams = {
  user_input: string
  question_count?: number
  difficulty?: 'easy' | 'medium' | 'hard' | 'mixed'
  doc_id?: string
}

// 更新资料参数
export type UpdateProfileParams = {
  nickname?: string
  avatar_url?: string
}

// 后端统一响应结构
export type ApiResponse<T> = {
  code: number
  message: string
  data: T
}
