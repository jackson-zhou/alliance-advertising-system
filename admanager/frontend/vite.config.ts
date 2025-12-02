import { defineConfig } from 'vite'
// @ts-ignore
import path from 'path'
// @ts-ignore
import { fileURLToPath } from 'url'
// @ts-ignore
import { readFileSync } from 'fs'

// @ts-ignore
const __dirname = path.dirname(fileURLToPath(import.meta.url))

export default defineConfig({
  root: __dirname,
  base: '/',
  publicDir: 'public', // 启用 public 目录用于开发环境
  build: {
    outDir: path.resolve(__dirname, '../src/main/resources/static/app'),
    emptyOutDir: true,
    assetsDir: 'assets',
  },
  server: {
    host: '0.0.0.0',
    port: 5173,
    open: false,
    // 确保正确处理所有路由，包括嵌套路由
    strictPort: false,
    proxy: {
      '/loginController.do': 'http://localhost:8080',
      '/myUser.do': 'http://localhost:8080',
      '/logout.do': 'http://localhost:8080',
      // 仅代理 API，避免前端路由被后端接管
      // 确保使用精确匹配，避免拦截前端路由
      '^/company/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      },
      '^/channel/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      },
      '^/ad-promotion/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      },
      '^/click-record/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      },
      '^/convert-record/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      },
      // 注意：必须在 convert-record 之后，且只匹配 /convert 本身，不匹配 /convert-record
      '^/convert$': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      },
      '^/admin/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      },
      '^/auth-user/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      },
      '^/api/': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path,
      }
      // 注意：不代理 /images，让 Vite 直接提供 public 目录中的静态资源
    }
  }
})
