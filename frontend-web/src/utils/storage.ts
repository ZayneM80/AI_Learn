// localStorage 中 token 的存取工具
const TOKEN_KEY = 'zayne_ai_token'

// 读取 token
export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) || ''
}

// 保存 token
export function setToken(token: string): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token)
  } else {
    localStorage.removeItem(TOKEN_KEY)
  }
}

// 清除 token
export function removeToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}
