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
import StudentProfile from '../views/StudentProfile.vue' // 学生个人中心
import StudentAudit from '../views/StudentAudit.vue' // 管理员审核页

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
      { path: 'audit', component: StudentAudit } // 管理员审核路由
    ]
  },

  // ========== 学生端路由 ==========
  {
    path: '/student',
    component: Layout, 
    children: [
      { path: 'dashboard', component: StudentHome },
      { path: 'notice', component: Notice }, // 学生端也能看公告
      { path: 'profile', component: StudentProfile } // 学生个人中心路由
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router