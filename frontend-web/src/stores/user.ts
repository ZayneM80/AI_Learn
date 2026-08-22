import { defineStore } from 'pinia'
import { ref } from 'vue'
import * as api from '@/api'
import { getToken, setToken, removeToken } from '@/utils/storage'
import type { UserProfile } from '@/api/types'

// 用户状态：token、用户资料、登录登出
export const useUserStore = defineStore('user', () => {
  const token = ref<string>(getToken())
  const userInfo = ref<UserProfile | null>(null)
  // 是否已登录
  const isLogin = ref<boolean>(!!token.value)

  // 登录或注册成功后保存 token + 用户简要信息
  function setLoginData(t: string) {
    token.value = t
    setToken(t)
    isLogin.value = true
  }

  // 拉取个人资料
  async function fetchProfile() {
    if (!token.value) return null
    const profile = await api.getProfile()
    userInfo.value = profile
    return profile
  }

  // 更新资料（昵称 / 头像等）
  // 后端 PUT /profile 现已返回完整 UserProfile，优先用它同步本地；
  // 兜底再做「乐观更新」，确保旧版本或网络降级情况下界面也会刷新。
  async function updateProfile(params: { nickname?: string; avatar_url?: string }) {
    const profile = await api.updateProfile(params)
    if (profile && typeof profile === 'object' && profile.id) {
      userInfo.value = profile as UserProfile
      return
    }
    if (userInfo.value) {
      if (params.nickname !== undefined && params.nickname !== null) {
        userInfo.value.nickname = params.nickname
      }
      if (params.avatar_url !== undefined && params.avatar_url !== null) {
        userInfo.value.avatar_url = params.avatar_url
      }
    }
  }

  // 登录
  async function login(username: string, password: string) {
    const res = await api.login(username, password)
    setLoginData(res.token)
    // 登录后拉取完整资料
    await fetchProfile()
    return res
  }

  // 注册
  async function register(username: string, password: string) {
    const res = await api.register(username, password)
    setLoginData(res.token)
    // 用简要信息初始化
    userInfo.value = {
      id: res.user.id,
      nickname: res.user.nickname,
      avatar_url: res.user.avatar_url,
      total_xp: res.user.total_xp,
      quiz_count: 0,
      correct_count: 0,
      average_accuracy: 0
    }
    await fetchProfile()
    return res
  }

  // 退出登录
  function logout() {
    token.value = ''
    userInfo.value = null
    isLogin.value = false
    removeToken()
  }

  return {
    token,
    userInfo,
    isLogin,
    setLoginData,
    fetchProfile,
    updateProfile,
    login,
    register,
    logout
  }
})
