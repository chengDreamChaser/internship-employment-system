<template>
  <div class="app-container">
    <!-- 移动端遮罩 -->
    <div v-if="mobileOpen" class="mobile-mask" @click="mobileOpen = false"></div>

    <!-- 左侧侧边栏 -->
    <el-aside :width="collapsed ? '72px' : '230px'" class="sidebar" :class="{ 'mobile-open': mobileOpen }">
      <div class="logo">
        <div class="logo-mark">
          <el-icon :size="20"><School /></el-icon>
        </div>
        <transition name="fade">
          <div v-if="!collapsed" class="logo-text">
            <div class="logo-title">{{ role === 'admin' ? '后台管理系统' : '学生实习系统' }}</div>
            <div class="logo-sub">Internship System</div>
          </div>
        </transition>
      </div>

      <el-menu
        :default-active="$route.path"
        class="custom-menu"
        :collapse="collapsed"
        background-color="transparent"
        text-color="rgba(226,232,240,0.72)"
        active-text-color="#ffffff"
        router
        @select="onMenuSelect"
      >
        <!-- 管理员菜单 -->
        <template v-if="role === 'admin'">
          <el-menu-item index="/home/dashboard"><el-icon><DataLine /></el-icon><template #title>数据看板</template></el-menu-item>
          <el-menu-item index="/home/student"><el-icon><User /></el-icon><template #title>学生管理</template></el-menu-item>
          <el-menu-item index="/home/company"><el-icon><OfficeBuilding /></el-icon><template #title>企业库管理</template></el-menu-item>
          <el-menu-item index="/home/internship"><el-icon><Briefcase /></el-icon><template #title>实习管理</template></el-menu-item>
          <el-menu-item index="/home/employment"><el-icon><DocumentChecked /></el-icon><template #title>就业管理</template></el-menu-item>
          <el-menu-item index="/home/map"><el-icon><Location /></el-icon><template #title>就业去向地图</template></el-menu-item>
          <el-menu-item index="/home/notice"><el-icon><Bell /></el-icon><template #title>公告管理</template></el-menu-item>
          <el-menu-item index="/home/audit"><el-icon><Stamp /></el-icon><template #title>修改审核</template></el-menu-item>
          <el-sub-menu index="sys">
            <template #title><el-icon><Setting /></el-icon><span>系统管理</span></template>
            <el-menu-item index="/home/teacher"><el-icon><Avatar /></el-icon>教师账号</el-menu-item>
            <el-menu-item index="/home/log"><el-icon><Tickets /></el-icon>操作日志</el-menu-item>
          </el-sub-menu>
        </template>

        <!-- 学生菜单 -->
        <template v-else>
          <el-menu-item index="/student/dashboard"><el-icon><HomeFilled /></el-icon><template #title>我的实习就业</template></el-menu-item>
          <el-menu-item index="/student/notice"><el-icon><Bell /></el-icon><template #title>系统公告</template></el-menu-item>
          <el-menu-item index="/student/profile"><el-icon><Setting /></el-icon><template #title>个人中心</template></el-menu-item>
        </template>
      </el-menu>

      <div class="sidebar-footer">
        <div v-if="!collapsed" class="footer-text">© 2026 实习就业管理系统</div>
      </div>
    </el-aside>

    <!-- 右侧内容区 -->
    <el-container class="right-container">
      <!-- 顶部导航栏 -->
      <el-header class="header">
        <div class="header-left">
          <div class="collapse-btn" @click="toggleSidebar">
            <el-icon :size="18">
              <component :is="isMobile ? Menu : (collapsed ? Expand : Fold)" />
            </el-icon>
          </div>
          <el-breadcrumb separator="/" class="crumb">
            <el-breadcrumb-item>{{ role === 'admin' ? '后台管理' : '学生中心' }}</el-breadcrumb-item>
            <el-breadcrumb-item>{{ currentMenuName }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <div class="user-info">
            <el-avatar :size="36" class="avatar">
              {{ role === 'admin' ? '管' : (userName ? userName.charAt(0) : '生') }}
            </el-avatar>
            <div class="user-meta">
              <div class="user-name">{{ role === 'admin' ? '教师 / 管理员' : userName }}</div>
              <div class="user-no">{{ role === 'admin' ? userNo : userNo }}</div>
            </div>
          </div>
          <el-divider direction="vertical" class="divider" />
          <el-button class="logout-btn" text @click="logout">
            <el-icon><SwitchButton /></el-icon>
            <span class="logout-text">退出登录</span>
          </el-button>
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
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DataLine, User, OfficeBuilding, Briefcase, DocumentChecked, Bell, Stamp,
  HomeFilled, Setting, School, Expand, Fold, SwitchButton,
  Location, Avatar, Tickets, Menu
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

const role = ref(localStorage.getItem('userRole') || 'admin')
const userNo = ref(localStorage.getItem('userNo') || '')
const userName = ref(localStorage.getItem('userName') || '')
const collapsed = ref(false)

// ============ 移动端适配 ============
const isMobile = ref(false)
const mobileOpen = ref(false)

const checkMobile = () => {
  isMobile.value = window.innerWidth <= 768
  if (isMobile.value) {
    collapsed.value = false
    mobileOpen.value = false
  }
}

const toggleSidebar = () => {
  if (isMobile.value) {
    mobileOpen.value = !mobileOpen.value
  } else {
    collapsed.value = !collapsed.value
  }
}

const onMenuSelect = () => {
  if (isMobile.value) mobileOpen.value = false
}

let resizeTimer = null
const onResize = () => {
  clearTimeout(resizeTimer)
  resizeTimer = setTimeout(checkMobile, 150)
}

const MENU_NAMES = {
  '/home/dashboard': '数据看板',
  '/home/student': '学生管理',
  '/home/company': '企业库管理',
  '/home/internship': '实习管理',
  '/home/employment': '就业管理',
  '/home/map': '就业去向地图',
  '/home/notice': '公告管理',
  '/home/audit': '修改审核',
  '/home/teacher': '教师账号',
  '/home/log': '操作日志',
  '/student/dashboard': '我的实习就业',
  '/student/notice': '系统公告',
  '/student/profile': '个人中心'
}

const currentMenuName = computed(() => MENU_NAMES[route.path] || '系统')

const logout = async () => {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  localStorage.removeItem('token')
  localStorage.removeItem('userRole')
  localStorage.removeItem('userNo')
  localStorage.removeItem('userName')
  localStorage.removeItem('classScope')
  ElMessage.success('已退出登录')
  router.push('/login')
}

onMounted(() => {
  checkMobile()
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  clearTimeout(resizeTimer)
})
</script>

<style scoped>
.app-container {
  display: flex;
  width: 100%;
  height: 100vh;
  overflow: hidden;
}

.right-container {
  display: flex;
  flex-direction: column;
  min-width: 0;
  height: 100vh;
  overflow: hidden;
  background: #eef2f7;
}

/* ============ 侧边栏 ============ */
.sidebar {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  height: 100vh;
  background: linear-gradient(180deg, #1e3c72 0%, #24468a 55%, #2a5298 100%);
  box-shadow: 2px 0 16px rgba(15, 23, 42, 0.18);
  transition: width 0.28s ease, transform 0.28s ease;
  overflow: hidden;
  z-index: 20;
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 64px;
  padding: 0 18px;
  flex-shrink: 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.logo-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  flex-shrink: 0;
  color: #fff;
  background: linear-gradient(135deg, #409eff, #6366f1);
  border-radius: 10px;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
}

.logo-title {
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 1px;
  color: #fff;
  white-space: nowrap;
}

.logo-sub {
  margin-top: 2px;
  font-size: 10px;
  letter-spacing: 1.4px;
  color: rgba(255, 255, 255, 0.45);
  text-transform: uppercase;
  white-space: nowrap;
}

.custom-menu {
  flex: 1;
  padding: 12px 10px;
  border-right: none;
  overflow-y: auto;
  overflow-x: hidden;
}

.custom-menu :deep(.el-menu-item) {
  height: 44px;
  margin: 4px 0;
  padding-left: 14px !important;
  border-radius: 10px;
  transition: all 0.25s ease;
  white-space: nowrap;
}

.custom-menu :deep(.el-menu-item .el-icon) {
  font-size: 18px;
  margin-right: 10px;
}

.custom-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.1) !important;
  color: #fff !important;
}

.custom-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(64, 158, 255, 0.85), rgba(99, 102, 241, 0.7)) !important;
  color: #fff !important;
  font-weight: 600;
  box-shadow: 0 4px 14px rgba(64, 158, 255, 0.35);
}

.custom-menu :deep(.el-sub-menu__title) {
  height: 44px;
  margin: 4px 0;
  padding-left: 14px !important;
  border-radius: 10px;
  color: rgba(226, 232, 240, 0.72);
}

.custom-menu :deep(.el-sub-menu__title:hover) {
  background: rgba(255, 255, 255, 0.1) !important;
  color: #fff !important;
}

.custom-menu :deep(.el-sub-menu .el-menu) {
  background: transparent !important;
}

.custom-menu.el-menu--collapse :deep(.el-menu-item) {
  padding: 0 !important;
  justify-content: center;
}
.custom-menu.el-menu--collapse :deep(.el-menu-item .el-icon) {
  margin-right: 0;
}

.sidebar-footer {
  flex-shrink: 0;
  padding: 12px 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.footer-text {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.35);
  white-space: nowrap;
}

/* ============ 顶部导航栏 ============ */
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 64px;
  flex-shrink: 0;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border-bottom: 1px solid #e8eef6;
  box-shadow: 0 2px 10px rgba(30, 60, 114, 0.05);
  z-index: 5;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 0;
}

.collapse-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  color: #4b5563;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s ease;
  flex-shrink: 0;
}

.collapse-btn:hover {
  color: #409eff;
  background: rgba(64, 158, 255, 0.1);
}

.crumb {
  font-size: 14px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  font-size: 15px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #409eff, #6366f1);
  box-shadow: 0 3px 10px rgba(64, 158, 255, 0.35);
  flex-shrink: 0;
}

.user-meta {
  line-height: 1.25;
}

.user-name {
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
}

.user-no {
  font-size: 12px;
  color: #9ca3af;
}

.logout-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #ef4444;
}

.logout-btn:hover {
  color: #dc2626;
  background: rgba(239, 68, 68, 0.08);
}

/* ============ 内容区 ============ */
.main-content {
  flex: 1;
  min-height: 0;
  padding: 20px 24px;
  overflow-y: auto;
  overflow-x: hidden;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.mobile-mask {
  display: none;
}

/* ============ 移动端适配 ============ */
@media (max-width: 768px) {
  .sidebar {
    position: fixed;
    left: 0;
    top: 0;
    bottom: 0;
    width: 230px !important;
    transform: translateX(-100%);
  }
  .sidebar.mobile-open {
    transform: translateX(0);
  }
  .mobile-mask {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(15, 23, 42, 0.45);
    z-index: 19;
  }
  .header {
    padding: 0 12px;
    height: 56px;
  }
  .crumb {
    display: none;
  }
  .user-meta {
    display: none;
  }
  .divider {
    display: none;
  }
  .logout-text {
    display: none;
  }
  .main-content {
    padding: 12px;
  }
}
</style>
