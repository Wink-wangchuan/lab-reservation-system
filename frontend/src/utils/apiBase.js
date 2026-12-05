/**
 * 接口根地址解析
 *
 * 生产环境存在两种访问方式，不能把接口地址写死：
 * 1. tailnet 直连前端静态服务（http://100.96.0.100:21031）：后端在同主机 21030；
 * 2. 通过域名 / 反向代理访问（https://lab.nebulark.me）：接口与页面同源，走 /api。
 *
 * 构建期仍可通过 VITE_API_BASE 显式覆盖（例如独立 API 域名）。
 */
export function resolveApiBase() {
  const configured = (import.meta.env.VITE_API_BASE || '').trim()
  if (configured) return configured.replace(/\/+$/, '')

  if (typeof window === 'undefined') return '/api'

  const { protocol, hostname, port } = window.location
  // 直连前端静态端口时，后端固定在同主机的 21030
  if (port === '21031') return `${protocol}//${hostname}:21030/api`
  // 域名 / 反向代理 / 开发代理：接口与页面同源
  return '/api'
}

export const API_BASE = resolveApiBase()
