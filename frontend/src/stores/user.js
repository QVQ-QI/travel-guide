import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(JSON.parse(localStorage.getItem('user') || 'null'))
  const role = ref(localStorage.getItem('role') || '')

  function login(data) {
    token.value = data.token
    user.value = data.user
    role.value = data.role
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data.user))
    localStorage.setItem('role', data.role)
  }
  function logout() {
    token.value = ''; user.value = null; role.value = ''
    localStorage.removeItem('token'); localStorage.removeItem('user'); localStorage.removeItem('role')
  }
  const isLogin = () => !!token.value
  const isAdmin = () => role.value === 'ADMIN'
  return { token, user, role, login, logout, isLogin, isAdmin }
})
