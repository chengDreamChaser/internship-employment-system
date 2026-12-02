import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Layout from '../views/Layout.vue'
import Dashboard from '../views/Dashboard.vue'
import Student from '../views/Student.vue'
import Internship from '../views/Internship.vue'
import Employment from '../views/Employment.vue'
import Notice from '../views/Notice.vue'
import Company from '../views/Company.vue'
import StudentHome from '../views/StudentHome.vue'
import StudentProfile from '../views/StudentProfile.vue'
import StudentAudit from '../views/StudentAudit.vue'
import TeacherManage from '../views/TeacherManage.vue'
import OperationLog from '../views/OperationLog.vue'
import EmploymentMap from '../views/EmploymentMap.vue'

const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', component: Login },

  // ========== 管理员端路由 ==========
  {
    path: '/home',
    component: Layout,
    children: [
      { path: 'dashboard', component: Dashboard },
      { path: 'student', component: Student },
      { path: 'company', component: Company },
      { path: 'internship', component: Internship },
      { path: 'employment', component: Employment },
      { path: 'notice', component: Notice },
      { path: 'audit', component: StudentAudit },
      { path: 'teacher', component: TeacherManage },
      { path: 'map', component: EmploymentMap },
      { path: 'log', component: OperationLog }
    ]
  },

  // ========== 学生端路由 ==========
  {
    path: '/student',
    component: Layout,
    children: [
      { path: 'dashboard', component: StudentHome },
      { path: 'notice', component: Notice },
      { path: 'profile', component: StudentProfile }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：未登录跳转登录页
router.beforeEach((to, from, next) => {
  if (to.path === '/login') return next()
  const role = localStorage.getItem('userRole')
  if (!role) {
    return next('/login')
  }
  next()
})

export default router
