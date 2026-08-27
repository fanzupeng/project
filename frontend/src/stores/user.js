import { defineStore } from 'pinia'
import { loginApi, registerApi, getUserInfo } from '@/api/auth'
import { getToken, setToken, removeToken } from '@/utils/token'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken() || '',
    userInfo: null
  }),
  getters: {
    isLoggedIn: (state) => !!state.token
  },
  actions: {
    async login(payload) {
      const data = await loginApi(payload)
      this.token = data.token
      setToken(data.token)
      this.userInfo = data.user
      return data
    },
    async register(payload) {
      const data = await registerApi(payload)
      this.token = data.token
      setToken(data.token)
      this.userInfo = data.user
      return data
    },
    async fetchUserInfo() {
      this.userInfo = await getUserInfo()
    },
    logout() {
      this.token = ''
      this.userInfo = null
      removeToken()
    }
  }
})
