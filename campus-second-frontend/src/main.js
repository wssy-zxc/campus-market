import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import router, { prefetchRoutes } from './router'
import App from './App.vue'
import './assets/styles/design-tokens.css'
import './assets/styles/cm.css'

const app = createApp(App)

// 全局注册 Element Plus 图标，模板里可以直接写 <Search /> 这类标签
for (const [name, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(name, component)
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus)

app.mount('#app')

// 首屏渲染完后，空闲时预取其余页面代码，避免第一次点某个入口时现场加载而卡顿
prefetchRoutes()
