<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span>个人中心</span>
        </div>
      </template>
      
      <el-descriptions title="我的基本信息" border column="2">
        <el-descriptions-item label="学号">{{ studentInfo.studentNo }}</el-descriptions-item>
        <el-descriptions-item label="姓名">{{ studentInfo.name }}</el-descriptions-item>
        <el-descriptions-item label="性别">{{ studentInfo.gender === 1 ? '男' : '女' }}</el-descriptions-item>
        <el-descriptions-item label="专业">{{ studentInfo.major }}</el-descriptions-item>
        <el-descriptions-item label="班级">{{ studentInfo.className }}</el-descriptions-item>
        <el-descriptions-item label="手机号">
          {{ studentInfo.phone }}
          <el-tag v-if="studentInfo.pendingPhone" type="warning" size="small" style="margin-left: 10px;">
            (修改至 {{ studentInfo.pendingPhone }} 等待审核中...)
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>

      <div style="margin-top: 30px;">
        <el-button type="primary" @click="openEditDialog">修改个人信息</el-button>
      </div>
    </el-card>

    <!-- 修改弹窗 -->
    <el-dialog v-model="dialogVisible" title="修改个人信息" width="500px">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="手机号">
          <el-input v-model="editForm.phone" />
          <span style="font-size: 12px; color: #999;">修改手机号需要老师审核通过后生效</span>
        </el-form-item>
        <el-form-item label="修改密码">
          <el-input v-model="editForm.password" type="password" placeholder="不修改请留空" show-password />
          <span style="font-size: 12px; color: #999;">密码修改立即生效，请牢记</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveInfo">提交保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const studentNo = localStorage.getItem('userNo')
const studentInfo = ref({})
const dialogVisible = ref(false)
const editForm = reactive({ id: null, phone: '', password: '' })

// 加载个人信息
const loadInfo = async () => {
  const res = await axios.get(`http://localhost:8080/student/info/${studentNo}`)
  if (res.data.code === 200) {
    studentInfo.value = res.data.data
    editForm.id = res.data.data.id
    editForm.phone = res.data.data.phone
  }
}

// 打开修改弹窗
const openEditDialog = () => {
  editForm.password = '' 
  dialogVisible.value = true
}

// 保存修改
const saveInfo = async () => {
  const res = await axios.put('http://localhost:8080/student/updateInfo', editForm)
  if (res.data.code === 200) {
    ElMessage.success(res.data.msg)
    dialogVisible.value = false
    loadInfo() // 刷新数据
  } else {
    ElMessage.error(res.data.msg || '修改失败')
  }
}

onMounted(() => {
  loadInfo()
})
</script>