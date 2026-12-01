<template>
  <el-container class="app-container">
    <!-- 左侧侧边栏 -->
    <el-aside width="220px" class="sidebar">
      <div class="logo">
        <h3>{{ role === 'admin' ? '后台管理系统' : '学生实习系统' }}</h3>
      </div>
      
      <el-menu
        :default-active="$route.path"
        class="custom-menu"
        background-color="transparent"
        text-color="rgba(255,255,255,0.7)"
        active-text-color="#409EFF"
        router
      >
        <!-- 管理员菜单 -->
        <template v-if="role === 'admin'">
          <el-menu-item index="/home/dashboard"><el-icon><DataLine /></el-icon>首页看板</el-menu-item>
          <el-menu-item index="/home/student"><el-icon><User /></el-icon>学生管理</el-menu-item>
          <el-menu-item index="/home/company"><el-icon><OfficeBuilding /></el-icon>企业库管理</el-menu-item>
          <el-menu-item index="/home/internship"><el-icon><Briefcase /></el-icon>实习管理</el-menu-item>
          <el-menu-item index="/home/employment"><el-icon><DocumentChecked /></el-icon>就业管理</el-menu-item>
          <el-menu-item index="/home/notice"><el-icon><Bell /></el-icon>公告管理</el-menu-item>
          <el-menu-item index="/home/audit"><el-icon><Stamp /></el-icon>修改审核</el-menu-item>
        </template>
        
        <!-- 学生菜单 -->
        <template v-else>
          <el-menu-item index="/student/dashboard"><el-icon><HomeFilled /></el-icon>我的实习就业</el-menu-item>
          <el-menu-item index="/student/notice"><el-icon><Bell /></el-icon>系统公告</el-menu-item>
          <el-menu-item index="/student/profile"><el-icon><Setting /></el-icon>个人中心</el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <!-- 右侧内容区 -->
    <el-container>
      <!-- 顶部导航栏 -->
      <el-header class="header">
        <div class="header-left">
          <span class="welcome-text">欢迎使用实习就业管理系统</span>
        </div>
        <div class="header-right">
          <div class="user-info">
            <!-- 头像区域：改为动态显示名字首字 -->
            <el-avatar :size="34" class="avatar">
              {{ role === 'admin' ? '管' : (userName ? userName.charAt(0) : '生') }}
            </el-avatar>
            <span class="user-name">
              {{ role === 'admin' ? '教师 / 管理员' : userName }}
              <span v-if="role !== 'admin'" class="user-no">({{ userNo }})</span>
            </span>
          </div>
          <el-button type="danger" size="small" round @click="logout">退出登录</el-button>
        </div>
      </el-header>
      
      <!-- 页面主体数据区 -->
      <el-main class="main-content">
        <router-view v-slot="{ Component }">
          <transition name="fade-transform" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
// 引入需要的图标
import { 
  DataLine, User, OfficeBuilding, Briefcase, DocumentChecked, Bell, Stamp, 
  HomeFilled, Setting 
} from '@element-plus/icons-vue'

const router = useRouter()

const role = ref(localStorage.getItem('userRole') || 'admin')
const userNo = ref(localStorage.getItem('userNo') || '')
const userName = ref(localStorage.getItem('userName') || '')

const logout = () => {
  localStorage.removeItem('userRole')
  localStorage.removeItem('userNo')
  localStorage.removeItem('userName')
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
/* 整体布局 */
.app-container {
  height: 100vh;
  background-color: #f0f2f5;
}

/* 侧边栏 */
.sidebar {
  background: linear-gradient(180deg, #1e3c72 0%, #2a5298 100%);
  box-shadow: 2px 0 8px rgba(0,0,0,0.15);
  z-index: 10;
  display: flex;
  flex-direction: column;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  letter-spacing: 2px;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}
.logo h3 {
  margin: 0;
  font-weight: 600;
}

/* 菜单自定义 */
.custom-menu {
  border-right: none;
  flex: 1;
  padding-top: 10px;
}
.custom-menu :deep(.el-menu-item) {
  margin: 5px 10px;
  border-radius: 8px;
  transition: all 0.3s;
}
.custom-menu :deep(.el-menu-item:hover) {
  background: rgba(255,255,255,0.1) !important;
  transform: translateX(5px);
}
.custom-menu :deep(.el-menu-item.is-active) {
  background: rgba(64, 158, 255, 0.2) !important;
  border-left: 4px solid #409EFF;
  color: #409EFF !important;
  font-weight: bold;
}
.custom-menu :deep(.el-icon) {
  margin-right: 10px;
}

/* 顶部导航栏 */
.header {
  background-color: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #ebeef5;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 30px;
  box-shadow: 0 2px 10px rgba(0,0,0,0.05);
  z-index: 5;
}
.welcome-text {
  font-size: 15px;
  color: #606266;
  font-weight: 500;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}
.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 头像样式 */
.avatar {
  background: linear-gradient(135deg, #409EFF, #2b85e4);
  font-weight: bold;
  color: #fff;
  font-size: 16px;
}

.user-name {
  font-size: 14px;
  color: #303133;
  font-weight: bold;
}
.user-no {
  color: #909399;
  font-size: 13px;
  font-weight: normal;
}

/* 内容区 */
.main-content {
  padding: 20px;
  overflow-y: auto;
}
/* 路由切换动画 */
.fade-transform-enter-active,
.fade-transform-leave-active {
  transition: all 0.3s;
}
.fade-transform-enter-from {
  opacity: 0;
  transform: translateX(-20px);
}
.fade-transform-leave-to {
  opacity: 0;
  transform: translateX(20px);
}
</style>