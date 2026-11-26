import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import path from 'path'

export default defineConfig({
  plugins: [
    vue(),
    // 按需解析 Element Plus 组件。
    // 注意这是 unplugin-vue-components 的 Components 插件（之前命名成 AutoImport 容易误会），
    // 组件样式仍由 main.js 里的全量 index.css 提供，保持原样不动。
    Components({
      resolvers: [ElementPlusResolver()]
    })
  ],

  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src')
    }
  },

  // 关键：把用到的依赖在启动时就全部预打包好。
  //
  // 不配这一段时 Vite 是「扫到才打包」：echarts 只有进 /admin 数据看板才会用到，
  // 第一次点进去时 Vite 才发现这个新依赖，于是重新预打包并强制整页刷新，
  // 表现就是「点一个没用过的按钮要加载好久」。预打包后启动即完成，点击不再触发重打包。
  optimizeDeps: {
    include: [
      'vue',
      'vue-router',
      'pinia',
      'axios',
      'element-plus',
      '@element-plus/icons-vue',
      'echarts'
    ]
  },

  server: {
    host: '0.0.0.0',
    port: 5173,
    allowedHosts: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
