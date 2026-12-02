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
          {{ studentInfo.phone || '未填写' }}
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
    <el-dialog v-model="dialogVisible" title="修改个人信息" width="500px" @closed="formRef?.clearValidate()">
      <el-form ref="formRef" :model="editForm" :rules="rules" label-width="80px">
        <el-form-item label="手机号" prop="phone">
          <el-input
            v-model="editForm.phone"
            placeholder="11 位手机号"
            maxlength="13"
            clearable
            @input="onPhoneInput"
          />
          <span class="form-tip">修改手机号需要老师审核通过后生效</span>
        </el-form-item>
        <el-form-item label="修改密码" prop="password">
          <el-input v-model="editForm.password" type="password" placeholder="不修改请留空" show-password maxlength="20" />
          <span class="form-tip">密码修改立即生效，请牢记</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveInfo">提交保存</el-button>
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
const saving = ref(false)
const formRef = ref(null)
const editForm = reactive({ id: null, phone: '', password: '' })

const cleanPhone = (v) => (v || '').replace(/[\s()（）\-－.]/g, '')
const isMobile = (v) => /^1[3-9]\d{9}$/.test(v)

const onPhoneInput = (val) => {
  const filtered = (val || '').replace(/[^\d]/g, '')
  if (filtered !== val) editForm.phone = filtered
}

const validatePhone = (rule, value, callback) => {
  if (!value || !value.trim()) return callback()
  const cleaned = cleanPhone(value)
  if (!isMobile(cleaned)) {
    return callback(new Error('请输入 11 位手机号，且以 13-19 开头'))
  }
  return callback()
}

const validatePassword = (rule, value, callback) => {
  if (!value) return callback()
  if (value.length < 6) return callback(new Error('密码至少 6 位'))
  if (value.length > 20) return callback(new Error('密码最多 20 位'))
  return callback()
}

const rules = {
  phone: [{ validator: validatePhone, trigger: 'blur' }],
  password: [{ validator: validatePassword, trigger: 'blur' }]
}

// 加载个人信息
const loadInfo = async () => {
  const res = await axios.get(`/api/student/info/${studentNo}`)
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
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = { id: editForm.id, phone: cleanPhone(editForm.phone), password: editForm.password }
    const res = await axios.put('/api/student/updateInfo', payload)
    if (res.data.code === 200) {
      ElMessage.success(res.data.msg)
      dialogVisible.value = false
      loadInfo() // 刷新数据
    } else {
      ElMessage.error(res.data.msg || '修改失败')
    }
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadInfo()
})
</script>

<style scoped>
.form-tip {
  font-size: 12px;
  color: #999;
}
</style>
