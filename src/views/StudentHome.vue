<template>
  <div>
    <el-tabs v-model="activeTab" type="border-card">
      <!-- 我的实习 -->
      <el-tab-pane label="我的实习" name="internship">
        <el-button type="primary" @click="openInternDialog" style="margin-bottom: 20px;">提交新实习</el-button>
        <el-table :data="internshipList" border>
          <el-table-column prop="companyName" label="实习企业" />
          <el-table-column prop="position" label="实习岗位" />
          <el-table-column prop="startDate" label="开始日期" />
          <el-table-column prop="endDate" label="结束日期" />
          <el-table-column prop="status" label="审核状态" width="120">
            <template #default="scope">
              <el-tag :type="scope.row.status === 0 ? 'warning' : (scope.row.status === 1 ? 'success' : 'danger')">
                {{ scope.row.status === 0 ? '待审核' : (scope.row.status === 1 ? '已通过' : '已驳回') }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 我的就业 -->
      <el-tab-pane label="我的就业" name="employment">
        <el-button type="success" @click="openEmployDialog" style="margin-bottom: 20px;">登记就业信息</el-button>
        <el-table :data="employmentList" border>
          <el-table-column prop="companyName" label="就业企业" />
          <el-table-column prop="position" label="就业岗位" />
          <el-table-column prop="salary" label="薪资" />
          <el-table-column prop="signDate" label="签约日期" />
          <el-table-column prop="status" label="审核状态" width="120">
            <template #default="scope">
              <el-tag :type="scope.row.status === 0 ? 'warning' : (scope.row.status === 1 ? 'success' : 'danger')">
                {{ scope.row.status === 0 ? '待审核' : (scope.row.status === 1 ? '已通过' : '已驳回') }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 提交实习弹窗 -->
    <el-dialog v-model="internDialog" title="提交实习记录" width="500px">
      <el-form :model="internForm" label-width="80px">
        <el-form-item label="实习企业">
          <!-- 核心：加入 filterable 和 allow-create -->
          <el-select 
            v-model="internForm.companyName" 
            placeholder="请选择或直接输入企业名称" 
            filterable 
            allow-create 
            default-first-option
            style="width: 100%;"
          >
            <el-option v-for="item in companyList" :key="item.id" :label="item.companyName" :value="item.companyName" />
          </el-select>
        </el-form-item>
        <el-form-item label="实习岗位">
          <el-input v-model="internForm.position" placeholder="如：Java开发" />
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker v-model="internForm.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker v-model="internForm.endDate" type="date" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="internDialog = false">取消</el-button>
        <el-button type="primary" @click="submitInternship">提交</el-button>
      </template>
    </el-dialog>

    <!-- 登记就业弹窗 -->
    <el-dialog v-model="employDialog" title="登记就业信息" width="500px">
      <el-form :model="employForm" label-width="80px">
        <el-form-item label="就业企业">
          <!-- 核心：加入 filterable 和 allow-create -->
          <el-select 
            v-model="employForm.companyName" 
            placeholder="请选择或直接输入企业名称" 
            filterable 
            allow-create 
            default-first-option
            style="width: 100%;"
          >
            <el-option v-for="item in companyList" :key="item.id" :label="item.companyName" :value="item.companyName" />
          </el-select>
        </el-form-item>
        <el-form-item label="就业岗位">
          <el-input v-model="employForm.position" placeholder="如：Java开发" />
        </el-form-item>
        <el-form-item label="薪资">
          <el-input v-model="employForm.salary" placeholder="如：10k-15k" />
        </el-form-item>
        <el-form-item label="签约日期">
          <el-date-picker v-model="employForm.signDate" type="date" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="employDialog = false">取消</el-button>
        <el-button type="primary" @click="submitEmployment">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const activeTab = ref('internship')
const studentNo = localStorage.getItem('userNo') || '20230003'

// 企业列表
const companyList = ref([])

// 实习相关
const internshipList = ref([])
const internDialog = ref(false)
const internForm = reactive({ studentNo, companyName: '', position: '', startDate: '', endDate: '' })

// 就业相关
const employmentList = ref([])
const employDialog = ref(false)
const employForm = reactive({ studentNo, companyName: '', position: '', salary: '', signDate: '' })

// 获取企业列表
const loadCompanies = async () => {
  const res = await axios.get('http://localhost:8080/company/list')
  if (res.data.code === 200) {
    companyList.value = res.data.data
  }
}

// 获取实习列表
const loadInternships = async () => {
  const res = await axios.get('http://localhost:8080/internship/page', {
    params: { pageNum: 1, pageSize: 100, studentNo }
  })
  if (res.data.code === 200) {
    internshipList.value = res.data.data.records
  }
}

// 获取就业列表
const loadEmployments = async () => {
  const res = await axios.get('http://localhost:8080/employment/page', {
    params: { pageNum: 1, pageSize: 100, studentNo }
  })
  if (res.data.code === 200) {
    employmentList.value = res.data.data.records
  }
}

// 提交实习
const submitInternship = async () => {
  if(!internForm.companyName || !internForm.position) return ElMessage.warning('请填写完整')
  const res = await axios.post('http://localhost:8080/internship/submit', internForm)
  if (res.data.code === 200) {
    ElMessage.success('提交成功，等待审核')
    internDialog.value = false
    loadInternships()
  }
}

// 提交就业
const submitEmployment = async () => {
  if(!employForm.companyName || !employForm.position) return ElMessage.warning('请填写完整')
  const res = await axios.post('http://localhost:8080/employment/submit', employForm)
  if (res.data.code === 200) {
    ElMessage.success('登记成功，等待审核')
    employDialog.value = false
    loadEmployments()
  }
}

const openInternDialog = () => {
  internForm.companyName = ''
  internForm.position = ''
  internForm.startDate = ''
  internForm.endDate = ''
  internDialog.value = true
}

const openEmployDialog = () => {
  employForm.companyName = ''
  employForm.position = ''
  employForm.salary = ''
  employForm.signDate = ''
  employDialog.value = true
}

onMounted(() => {
  loadCompanies()
  loadInternships()
  loadEmployments()
})
</script>