import axios from 'axios'
import router from '@/router'
import { getToken, removeToken } from './auth'
import { API_BASE } from './apiBase'

// 统一 HTTP 客户端
// 接口地址按当前访问来源自动解析：tailnet 直连走 21030，域名访问走同源 /api
const service = axios.create({
  baseURL: API_BASE,
  timeout: 20000
})

/**
 * 把后端返回的站内资源路径（如 /api/profile/avatar/1）解析为可直接访问的地址
 *
 * <p><img>/<el-avatar> 不会走 axios 的 baseURL。当接口是绝对地址时
 * 需要把路径拼到同一个 origin 上；同源访问时保持相对路径即可。</p>
 */
export function resolveAssetUrl(path) {
  if (!path) return ''
  // 外链、data URI、blob 原样返回
  if (/^(https?:)?\/\//i.test(path) || /^(data|blob):/i.test(path)) return path
  if (/^https?:\/\//i.test(API_BASE)) {
    const origin = new URL(API_BASE).origin
    if (path.startsWith('/api/')) return origin + path
    return `${origin}/api${path.startsWith('/') ? path : `/${path}`}`
  }
  return path
}

// —— 请求拦截：附加 JWT ——
service.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// —— 响应拦截：统一解包 + 错误提示 + 401 跳登录 ——
// 同一页面往往并发多个请求，令牌失效时会同时返回 401；
// 用该标记保证只提示并跳转一次，避免连续弹出多条「登录已失效」
let handlingUnauthorized = false

service.interceptors.response.use(
  (response) => {
    // 文件下载（二进制）直接返回
    if (response.config.responseType === 'blob') {
      return response
    }
    const res = response.data
    // code=200 为成功，取出业务数据
    if (res.code === 200) {
      return res.data
    }
    // 业务错误统一提示
    ElMessage.error(res.message || '操作失败')
    return Promise.reject(res)
  },
  (error) => {
    // HTTP 层错误
    const status = error.response?.status
    if (status === 401) {
      if (!handlingUnauthorized) {
        handlingUnauthorized = true
        ElMessage.error('登录已失效，请重新登录')
        removeToken()
        router.push('/login').finally(() => {
          // 留出跳转时间后复位，保证新会话再次过期时仍能正常提示
          setTimeout(() => { handlingUnauthorized = false }, 1000)
        })
      }
    } else if (status === 403) {
      ElMessage.error('无权限访问该资源')
    } else {
      const msg = error.response?.data?.message || error.message || '网络异常'
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export default service