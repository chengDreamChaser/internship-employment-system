<template>
  <div class="login-container">
    <vue-particles id="tsparticles" :options="particlesOptions" />

    <!-- 左侧品牌介绍区 -->
    <div class="brand-panel">
      <div class="brand-badge">毕业设计 · 综合实训</div>
      <h1 class="brand-title">高校学生<br />实习就业情况管理系统</h1>
      <p class="brand-desc">
        实习申请在线提交 · 教师审核流转 · 就业去向统计<br />
        一站式管理学生从实习到就业的全过程
      </p>

      <div class="feature-list">
        <div class="feature-item">
          <div class="feature-icon">📋</div>
          <div>
            <div class="feature-title">实习申请与审核</div>
            <div class="feature-sub">学生提交、教师批量审核、驳回留痕</div>
          </div>
        </div>
        <div class="feature-item">
          <div class="feature-icon">📊</div>
          <div>
            <div class="feature-title">数据统计看板</div>
            <div class="feature-sub">审核状态、专业去向、企业分布一目了然</div>
          </div>
        </div>
        <div class="feature-item">
          <div class="feature-icon">🔐</div>
          <div>
            <div class="feature-title">安全鉴权</div>
            <div class="feature-sub">JWT 令牌 · BCrypt 密码加密 · 操作日志</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧登录卡片 -->
    <div class="login-box">
      <div class="login-header">
        <div class="logo-circle">
          <el-icon :size="26"><School /></el-icon>
        </div>
        <h2 class="title">欢迎登录</h2>
        <p class="subtitle">实习就业情况管理系统</p>
      </div>

      <div class="role-switch">
        <div class="role-item" :class="{ active: role === 'admin' }" @click="switchRole('admin')">
          <el-icon><UserFilled /></el-icon>
          <span>教师 / 管理员</span>
        </div>
        <div class="role-item" :class="{ active: role === 'student' }" @click="switchRole('student')">
          <el-icon><Avatar /></el-icon>
          <span>学生</span>
        </div>
      </div>

      <el-form label-width="0" autocomplete="off" @submit.prevent>
        <el-form-item>
          <el-input
            v-model="username"
            :placeholder="role === 'admin' ? '请输入管理员账号' : '请输入学号'"
            :prefix-icon="User"
            size="large"
            autocomplete="new-password"
            clearable
          />
        </el-form-item>

        <el-form-item>
          <el-input
            v-model="password"
            type="password"
            placeholder="请输入密码"
            :prefix-icon="Lock"
            show-password
            size="large"
            autocomplete="new-password"
            @keyup.enter="login"
          />
        </el-form-item>

        <div class="login-options">
          <el-checkbox v-model="rememberMe">记住账号</el-checkbox>
        </div>

        <el-button type="primary" class="login-btn" size="large" :loading="loading" @click="login">
          登 录
        </el-button>
      </el-form>

      <div class="login-tip">
        <span v-if="role === 'admin'">默认账号：admin / 123456</span>
        <span v-else>忘记密码请联系老师重置为 123456</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { User, Lock, School, UserFilled, Avatar } from '@element-plus/icons-vue'

const role = ref('admin')
const username = ref('')
const password = ref('')
const rememberMe = ref(false)
const loading = ref(false)
const router = useRouter()

const particlesOptions = {
  background: { color: { value: 'transparent' } },
  fpsLimit: 60,
  particles: {
    color: { value: ['#67e8f9', '#a5b4fc', '#f0abfc'] },
    links: { color: '#94a3b8', distance: 150, enable: true, opacity: 0.25, width: 1 },
    move: { enable: true, speed: 1.2, direction: 'none', random: true },
    number: { value: 70, density: { enable: true } },
    opacity: { value: { min: 0.2, max: 0.6 } },
    size: { value: { min: 1, max: 3 } }
  },
  detectRetina: true
}

const loadAccount = (targetRole) => {
  username.value = ''
  password.value = ''
  const savedUser = localStorage.getItem(`rememberedUser_${targetRole}`)
  if (savedUser) {
    username.value = savedUser
    rememberMe.value = true
  } else {
    rememberMe.value = false
  }
}

const switchRole = (newRole) => {
  if (role.value === newRole) return
  role.value = newRole
  loadAccount(newRole)
}

onMounted(() => {
  loadAccount('admin')
})

const login = async () => {
  if (!username.value || !password.value) return ElMessage.warning('请输入账号和密码')

  if (rememberMe.value) {
    localStorage.setItem(`rememberedUser_${role.value}`, username.value)
  } else {
    localStorage.removeItem(`rememberedUser_${role.value}`)
  }

  loading.value = true
  try {
    const res = await axios.post('/api/auth/login', {
      username: username.value,
      password: password.value,
      role: role.value === 'admin' ? 'admin' : 'student'
    })

    if (res.data.code !== 200) {
      ElMessage.error(res.data.msg || '登录失败')
      return
    }

    const data = res.data.data
    localStorage.setItem('token', data.token)
    localStorage.setItem('userRole', data.role)
    localStorage.setItem('userNo', data.username)
    localStorage.setItem('userName', data.name)
    if (data.classScope) localStorage.setItem('classScope', data.classScope)

    ElMessage.success(`欢迎回来，${data.name}`)
    router.push(data.role === 'student' ? '/student/dashboard' : '/home/dashboard')
  } catch (error) {
    ElMessage.error('网络请求失败，请检查后端是否启动')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 80px;
  height: 100vh;
  overflow: hidden;
  background:
    radial-gradient(circle at 15% 20%, rgba(64, 158, 255, 0.25), transparent 45%),
    radial-gradient(circle at 85% 75%, rgba(139, 92, 246, 0.28), transparent 45%),
    linear-gradient(135deg, #0f172a 0%, #1e293b 55%, #312e81 100%);
}

#tsparticles {
  position: absolute;
  inset: 0;
  z-index: 0;
}

.brand-panel {
  position: relative;
  z-index: 1;
  max-width: 460px;
  color: #e2e8f0;
  animation: floatIn 0.8s ease;
}

.brand-badge {
  display: inline-block;
  padding: 4px 12px;
  margin-bottom: 20px;
  font-size: 13px;
  letter-spacing: 1px;
  color: #93c5fd;
  background: rgba(147, 197, 253, 0.12);
  border: 1px solid rgba(147, 197, 253, 0.3);
  border-radius: 20px;
}

.brand-title {
  margin-bottom: 18px;
  font-size: 38px;
  font-weight: 700;
  line-height: 1.3;
  letter-spacing: 1px;
  background: linear-gradient(120deg, #ffffff 20%, #93c5fd 60%, #c4b5fd 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.brand-desc {
  margin-bottom: 40px;
  font-size: 15px;
  line-height: 1.9;
  color: #94a3b8;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 16px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 12px;
  backdrop-filter: blur(6px);
  transition: all 0.3s ease;
}

.feature-item:hover {
  background: rgba(255, 255, 255, 0.08);
  transform: translateX(6px);
}

.feature-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  font-size: 18px;
  background: rgba(96, 165, 250, 0.15);
  border-radius: 10px;
}

.feature-title {
  margin-bottom: 3px;
  font-size: 14px;
  font-weight: 600;
  color: #e2e8f0;
}

.feature-sub {
  font-size: 12px;
  color: #94a3b8;
}

.login-box {
  position: relative;
  z-index: 1;
  width: 400px;
  padding: 40px 36px 28px;
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 20px;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.45);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  animation: floatIn 0.8s ease 0.1s both;
}

.login-header {
  margin-bottom: 24px;
  text-align: center;
}

.logo-circle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  margin-bottom: 14px;
  color: #fff;
  background: linear-gradient(135deg, #409eff, #6366f1);
  border-radius: 50%;
  box-shadow: 0 8px 20px rgba(64, 158, 255, 0.4);
}

.title {
  margin-bottom: 6px;
  font-size: 24px;
  font-weight: 600;
  letter-spacing: 2px;
  color: #fff;
}

.subtitle {
  font-size: 13px;
  color: #94a3b8;
  letter-spacing: 1px;
}

.role-switch {
  display: flex;
  padding: 4px;
  margin-bottom: 22px;
  background: rgba(255, 255, 255, 0.06);
  border-radius: 10px;
}

.role-item {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 9px 0;
  font-size: 14px;
  color: #94a3b8;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.25s ease;
  user-select: none;
}

.role-item:hover {
  color: #e2e8f0;
}

.role-item.active {
  color: #fff;
  background: linear-gradient(135deg, #409eff, #6366f1);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.35);
}

:deep(.el-form-item) {
  margin-bottom: 18px;
}

:deep(.el-input__wrapper) {
  padding: 6px 14px;
  background-color: rgba(255, 255, 255, 0.08);
  border-radius: 10px;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.16) inset;
  transition: all 0.25s ease;
}

:deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(147, 197, 253, 0.5) inset;
}

:deep(.el-input__wrapper.is-focus) {
  background-color: rgba(255, 255, 255, 0.12);
  box-shadow: 0 0 0 1px #60a5fa inset, 0 0 0 4px rgba(96, 165, 250, 0.15);
}

:deep(.el-input__inner) {
  color: #f1f5f9;
  font-size: 14px;
}

:deep(.el-input__inner::placeholder) {
  color: rgba(148, 163, 184, 0.85);
}

:deep(.el-input__prefix-inner),
:deep(.el-input__suffix-inner) {
  color: #94a3b8;
}

.login-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

:deep(.el-checkbox__label) {
  font-size: 13px;
  color: #cbd5e1;
}

:deep(.el-checkbox__inner) {
  background-color: rgba(255, 255, 255, 0.08);
  border-color: rgba(255, 255, 255, 0.3);
}

:deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
  background-color: #409eff;
  border-color: #409eff;
}

.login-btn {
  width: 100%;
  height: 46px;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 6px;
  background: linear-gradient(90deg, #409eff, #6366f1) !important;
  border: none !important;
  border-radius: 10px !important;
  transition: all 0.3s ease;
}

.login-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(99, 102, 241, 0.45);
}

.login-tip {
  margin-top: 18px;
  font-size: 12px;
  color: #64748b;
  text-align: center;
}

@keyframes floatIn {
  from {
    opacity: 0.2;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .brand-panel,
  .login-box {
    animation: none;
  }
}

@media (max-width: 1100px) {
  .brand-panel {
    display: none;
  }
  .login-container {
    gap: 0;
    padding: 20px;
  }
  .login-box {
    width: 100%;
    max-width: 420px;
  }
}
</style>
