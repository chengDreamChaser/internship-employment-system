import { createApp } from 'vue'
import App from './App.vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import { ElMessage } from 'element-plus'
import './style.css'
import axios from 'axios'
import router from './router'
import zhCn from 'element-plus/es/locale/lang/zh-cn'

import Particles from '@tsparticles/vue3'
import { loadSlim } from '@tsparticles/slim'

const app = createApp(App)
app.use(ElementPlus, { locale: zhCn })
app.use(router)

app.use(Particles, {
  init: async (engine) => {
    await loadSlim(engine)
  }
})

// ============ 请求拦截器：自动带上 JWT ============
axios.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers = config.headers || {}
      config.headers.Authorization = 'Bearer ' + token
    }
    return config
  },
  (error) => Promise.reject(error)
)

// ============ 响应拦截器：401 自动跳登录 ============
axios.interceptors.response.use(
  (response) => {
    // 后端统一返回 Result，code 非 200 时提示错误
    const data = response.data
    if (data && typeof data.code !== 'undefined' && data.code === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userRole')
      ElMessage.error('登录已失效，请重新登录')
      router.push('/login')
    }
    return response
  },
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userRole')
      ElMessage.error('登录已失效，请重新登录')
      router.push('/login')
    } else {
      console.error('[接口请求失败]', error?.config?.url, error)
    }
    return Promise.reject(error)
  }
)

/**
 * 全局方法：window.open 下载文件时无法带请求头，把 token 拼到 URL 上，
 * 后端拦截器会从参数中读取。
 */
const openWithToken = (url) => {
  if (!url) return
  const token = localStorage.getItem('token') || ''
  const sep = url.includes('?') ? '&' : '?'
  window.open(token ? url + sep + 'token=' + encodeURIComponent(token) : url, '_blank')
}
app.config.globalProperties.openWithToken = openWithToken
window.openWithToken = openWithToken

app.config.globalProperties.$axios = axios
app.mount('#app')
