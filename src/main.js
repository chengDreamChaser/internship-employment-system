import { createApp } from 'vue'
import App from './App.vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import axios from 'axios'
import router from './router'

import Particles from "@tsparticles/vue3"
// 关键修改：从 slim 包导入 loadSlim
import { loadSlim } from "@tsparticles/slim"

const app = createApp(App)
app.use(ElementPlus)
app.use(router)

app.use(Particles, {
  init: async (engine) => {
    await loadSlim(engine)
  }
})

app.config.globalProperties.$axios = axios
app.mount('#app')