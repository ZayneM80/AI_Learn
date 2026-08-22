import { request } from './request'
import type {
  LoginResult,
  UserProfile,
  UpdateProfileParams,
  QuizHistoryList,
  QuizDetail,
  QuizData,
  QuizGenerateParams,
  QuizTaskStatus,
  ReportData,
  KbDocument
} from './types'

// ===== 用户相关 =====

// 注册
export function register(username: string, password: string) {
  return request<LoginResult>({
    url: '/v1/user/register',
    method: 'POST',
    data: { username, password }
  })
}

// 登录
export function login(username: string, password: string) {
  return request<LoginResult>({
    url: '/v1/user/login',
    method: 'POST',
    data: { username, password }
  })
}

// 获取个人资料
export function getProfile() {
  return request<UserProfile>({
    url: '/v1/user/profile',
    method: 'GET'
  })
}

// 更新个人资料
export function updateProfile(params: UpdateProfileParams) {
  return request<UserProfile>({
    url: '/v1/user/profile',
    method: 'PUT',
    data: params
  })
}

// 上传自定义头像（multipart field: file），返回 { avatar_url }
export function uploadAvatar(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request<{ avatar_url: string }>({
    url: '/v1/user/avatar',
    method: 'POST',
    data: form,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 获取闯关历史列表
export function getQuizHistory(page = 1, page_size = 10) {
  return request<QuizHistoryList>({
    url: '/v1/user/quizzes',
    method: 'GET',
    params: { page, page_size }
  })
}

// 获取闯关详情
export function getQuizDetail(quizId: string) {
  return request<QuizDetail>({
    url: `/v1/user/quizzes/${quizId}`,
    method: 'GET'
  })
}

// ===== 出题相关 =====

// 同步出题
export function generateQuiz(params: QuizGenerateParams) {
  return request<QuizData>({
    url: '/v1/quiz/generate',
    method: 'POST',
    data: params
  })
}

// 异步出题
export function generateQuizAsync(params: QuizGenerateParams) {
  return request<{ task_id: string }>({
    url: '/v1/quiz/generate/async',
    method: 'POST',
    data: params
  })
}

// 查询异步任务状态
export function getQuizTaskStatus(taskId: string) {
  return request<QuizTaskStatus>({
    url: `/v1/quiz/task/${taskId}`,
    method: 'GET'
  })
}

// ===== 报告相关 =====

// 生成学习报告
export function generateReport(params: {
  quiz_id: string
  topic: string
  questions: unknown[]
  answer_records: unknown[]
}) {
  return request<ReportData>({
    url: '/v1/report/generate',
    method: 'POST',
    data: params
  })
}

// ===== 知识库相关 =====

// 上传文档（multipart field: file）
export function uploadDocument(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request<{ doc_id: string }>({
    url: '/v1/knowledge/documents',
    method: 'POST',
    data: form,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 获取文档列表
export function listDocuments() {
  return request<KbDocument[]>({
    url: '/v1/knowledge/documents',
    method: 'GET'
  })
}

// 获取单个文档
export function getDocument(docId: string) {
  return request<KbDocument>({
    url: `/v1/knowledge/documents/${docId}`,
    method: 'GET'
  })
}

// 删除文档
export function deleteDocument(docId: string) {
  return request<void>({
    url: `/v1/knowledge/documents/${docId}`,
    method: 'DELETE'
  })
}
