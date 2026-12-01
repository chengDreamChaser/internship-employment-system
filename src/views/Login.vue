<template>
  <div class="login-container">
    <vue-particles id="tsparticles" :options="particlesOptions" />
    
    <div class="login-box">
      <h2 class="title">实习就业管理系统</h2>
      
      <!-- 这里的 autocomplete="off" 是阻止浏览器自动填充整个表单 -->
      <el-form label-width="0" autocomplete="off">
        <el-form-item class="role-item">
          <el-radio-group v-model="role" @change="onRoleChange">
            <el-radio label="admin">教师/管理员</el-radio>
            <el-radio label="student">学生</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <el-form-item>
          <el-input 
            v-model="username" 
            placeholder="请输入账号/学号" 
            prefix-icon="User" 
            size="large" 
            autocomplete="new-password"
          ></el-input>
        </el-form-item>
        
        <el-form-item>
          <el-input 
            v-model="password" 
            type="password" 
            placeholder="请输入密码" 
            show-password 
            prefix-icon="Lock" 
            size="large" 
            autocomplete="new-password" 
            @keyup.enter="login"
          ></el-input>
        </el-form-item>

        <div style="margin-bottom: 15px; display: flex; justify-content: space-between; align-items: center;">
          <el-checkbox v-model="rememberMe" style="color: #eee;">记住账号</el-checkbox>
        </div>
        
        <el-button type="primary" class="login-btn" size="large" @click="login">登 录</el-button>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import axios from 'axios'

const role = ref('admin')
const username = ref('')
const password = ref('')
const rememberMe = ref(false)
const router = useRouter()

const particlesOptions = {
  background: { color: { value: 'transparent' } },
  fpsLimit: 60,
  particles: {
    color: { value: '#409EFF' },
    links: { color: '#409EFF', distance: 150, enable: true, opacity: 0.5, width: 1 },
    move: { enable: true, speed: 2 },
    number: { value: 60 },
    opacity: { value: 0.5 },
    size: { value: { min: 1, max: 3 } },
  },
}

// 加载对应角色的账号
const loadAccount = (targetRole) => {
  username.value = '' // 先绝对清空
  password.value = ''
  
  const savedUser = localStorage.getItem(`rememberedUser_${targetRole}`)
  if (savedUser) {
    username.value = savedUser
    rememberMe.value = true
  } else {
    rememberMe.value = false
  }
}

// 页面加载时默认加载管理员
onMounted(() => {
  loadAccount('admin')
})

// 切换角色时触发
const onRoleChange = (newRole) => {
  loadAccount(newRole)
}

const login = async () => {
  if (!username.value || !password.value) return ElMessage.warning('请输入账号和密码')

  // 处理记住账号
  if (rememberMe.value) {
    localStorage.setItem(`rememberedUser_${role.value}`, username.value)
  } else {
    localStorage.removeItem(`rememberedUser_${role.value}`)
  }

  if (role.value === 'admin') {
    if (username.value === 'admin' && password.value === '123456') {
      ElMessage.success('管理员登录成功')
      localStorage.setItem('userRole', 'admin')
      localStorage.setItem('userNo', 'admin')
      localStorage.setItem('userName', '管理员')
      router.push('/home/dashboard')
    } else {
      ElMessage.error('管理员账号或密码错误')
    }
    return
  }

  if (role.value === 'student') {
    try {
      const res = await axios.get('http://localhost:8080/student/page', {
        params: { pageNum: 1, pageSize: 1, studentNo: username.value, password: password.value }
      })
      if (res.data.code === 200) {
        if (res.data.data.total > 0) {
          const student = res.data.data.records[0]
          ElMessage.success(`欢迎回来，${student.name}`)
          localStorage.setItem('userRole', 'student')
          localStorage.setItem('userNo', username.value)
          localStorage.setItem('userName', student.name)
          router.push('/student/dashboard')
        } else {
          ElMessage.error('该学号不存在')
        }
      } else {
        ElMessage.error(res.data.msg || '账号或密码错误')
      }
    } catch (error) {
      ElMessage.error('网络请求失败')
    }
  }
}
</script>

<style scoped>
/* 样式不变 */
.login-container { display: flex; justify-content: center; align-items: center; height: 100vh; background: #2d3a4b; position: relative; }
#tsparticles { position: absolute; top: 0; left: 0; width: 100%; height: 100%; z-index: 0; }
.login-box { width: 380px; padding: 40px 35px 35px 35px; z-index: 1; background: rgba(255, 255, 255, 0.08); backdrop-filter: blur(15px); -webkit-backdrop-filter: blur(15px); border: 1px solid rgba(255, 255, 255, 0.15); border-radius: 16px; box-shadow: 0 15px 35px rgba(0, 0, 0, 0.4); }
.title { text-align: center; color: #ffffff; font-size: 26px; font-weight: 600; letter-spacing: 3px; margin-bottom: 30px; text-shadow: 0 2px 4px rgba(0,0,0,0.5); }
.role-item { display: flex; justify-content: center; margin-bottom: 25px; }
:deep(.el-radio) { color: #eee; margin: 0 15px; }
:deep(.el-radio__inner) { background: rgba(255, 255, 255, 0.2); border-color: rgba(255, 255, 255, 0.5); }
:deep(.el-radio__input.is-checked .el-radio__inner) { background: #409EFF; border-color: #409EFF; }
:deep(.el-radio__input.is-checked + .el-radio__label) { color: #409EFF; }
:deep(.el-input__wrapper) { background-color: rgba(255, 255, 255, 0.1); box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.2) inset; border-radius: 8px; padding: 5px 15px; }
:deep(.el-input__wrapper.is-focus) { box-shadow: 0 0 0 1px #409EFF inset; }
:deep(.el-input__inner) { color: #fff; }
:deep(.el-input__inner::placeholder) { color: rgba(255, 255, 255, 0.5); }
:deep(.el-checkbox__label) { color: #eee; }
:deep(.el-checkbox__inner) { background-color: rgba(255, 255, 255, 0.1); border-color: rgba(255, 255, 255, 0.3); }
:deep(.el-checkbox__input.is-checked .el-checkbox__inner) { background-color: #409EFF; border-color: #409EFF; }
.login-btn { width: 100%; height: 45px; font-size: 16px; font-weight: bold; letter-spacing: 6px; background: linear-gradient(90deg, #409EFF, #2b85e4); border: none; border-radius: 8px; margin-top: 15px; transition: all 0.3s ease; }
.login-btn:hover { background: linear-gradient(90deg, #66b1ff, #409EFF); transform: translateY(-2px); box-shadow: 0 6px 15px rgba(64, 158, 255, 0.4); }
</style>