<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="姓名">
          <el-input v-model="searchName" placeholder="请输入教师姓名" clearable @keyup.enter="handleSearch"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="success" @click="openAddDialog">新增教师</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table :data="tableData" border style="width: 100%">
        <el-table-column prop="username" label="登录账号" width="150" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="roleLevel" label="角色" width="130">
          <template #default="scope">
            <el-tag :type="scope.row.roleLevel === 0 ? 'danger' : 'primary'" effect="dark">
              {{ scope.row.roleLevel === 0 ? '超级管理员' : '普通教师' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="classScope" label="负责班级">
          <template #default="scope">
            <span v-if="scope.row.classScope">{{ scope.row.classScope }}</span>
            <el-tag v-else type="info" size="small">不限</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="联系电话" width="150" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="scope">
            <el-switch
              :model-value="scope.row.status === 1"
              @change="(val) => toggleStatus(scope.row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180">
          <template #default="scope">{{ formatTime(scope.row.createTime) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="240" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="openEditDialog(scope.row)">编辑</el-button>
            <el-button type="warning" size="small" @click="resetPassword(scope.row)">重置密码</el-button>
            <el-button
              type="danger"
              size="small"
              :disabled="scope.row.roleLevel === 0"
              @click="deleteTeacher(scope.row)"
            >删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination
          @size-change="loadData"
          @current-change="loadData"
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :page-sizes="[5, 10, 20]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑教师' : '新增教师'"
      width="540px"
      @closed="formRef?.clearValidate()"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="登录账号" prop="username">
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="字母数字，如 teacher001" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入教师姓名" />
        </el-form-item>
        <el-form-item label="角色">
          <el-radio-group v-model="form.roleLevel">
            <el-radio :value="1">普通教师</el-radio>
            <el-radio :value="0">超级管理员</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="负责班级">
          <el-select
            v-model="classScopeList"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="不选表示不限班级"
            style="width: 100%"
          >
            <el-option v-for="c in classOptions" :key="c" :label="c" :value="c" />
          </el-select>
          <div class="form-tip">教师只能审核自己负责班级的学生</div>
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="form.phone" placeholder="11 位手机号，可留空" maxlength="13" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码">
          <el-input v-model="initPassword" placeholder="默认 123456" maxlength="20" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const searchName = ref('')
const tableData = ref([])
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const classOptions = ref([])
const classScopeList = ref([])
const initPassword = ref('123456')

const form = reactive({
  id: null,
  username: '',
  name: '',
  roleLevel: 1,
  classScope: '',
  phone: ''
})

const cleanPhone = (v) => (v || '').replace(/[\s()（）\-－.]/g, '')

const validatePhone = (rule, value, callback) => {
  if (!value || !value.trim()) return callback()
  const c = cleanPhone(value)
  if (!/^1[3-9]\d{9}$/.test(c)) return callback(new Error('请输入 11 位手机号'))
  return callback()
}

const rules = {
  username: [
    { required: true, message: '请输入登录账号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]{3,20}$/, message: '3-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ validator: validatePhone, trigger: 'blur' }]
}

const formatTime = (t) => (t ? String(t).replace('T', ' ').substring(0, 19) : '')

const loadData = async () => {
  const res = await axios.get('/api/teacher/page', {
    params: { pageNum: pageNum.value, pageSize: pageSize.value, name: searchName.value }
  })
  if (res.data.code === 200) {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  } else {
    ElMessage.error(res.data.msg || '加载失败')
  }
}

const loadClasses = async () => {
  try {
    const res = await axios.get('/api/options/classes')
    if (res.data.code === 200) classOptions.value = res.data.data
  } catch (e) {}
}

const handleSearch = () => {
  pageNum.value = 1
  loadData()
}

const openAddDialog = () => {
  Object.assign(form, { id: null, username: '', name: '', roleLevel: 1, classScope: '', phone: '' })
  classScopeList.value = []
  initPassword.value = '123456'
  dialogVisible.value = true
}

const openEditDialog = (row) => {
  Object.assign(form, {
    id: row.id,
    username: row.username,
    name: row.name,
    roleLevel: row.roleLevel,
    classScope: row.classScope,
    phone: row.phone
  })
  classScopeList.value = row.classScope ? row.classScope.split(',').filter(Boolean) : []
  dialogVisible.value = true
}

const save = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = {
      id: form.id,
      username: form.username,
      name: form.name,
      roleLevel: form.roleLevel,
      classScope: classScopeList.value.join(','),
      phone: cleanPhone(form.phone)
    }
    let res
    if (form.id) {
      res = await axios.put('/api/teacher/update', payload)
    } else {
      res = await axios.post('/api/teacher/add', payload, { params: { password: initPassword.value || '123456' } })
    }
    if (res.data.code === 200) {
      ElMessage.success(res.data.data || '操作成功')
      dialogVisible.value = false
      loadData()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } finally {
    saving.value = false
  }
}

const toggleStatus = async (row, val) => {
  const target = val ? 1 : 0
  const res = await axios.put(`/api/teacher/status/${row.id}`, null, { params: { status: target } })
  if (res.data.code === 200) {
    ElMessage.success(res.data.data)
    loadData()
  } else {
    ElMessage.error(res.data.msg || '操作失败')
    loadData()
  }
}

const resetPassword = async (row) => {
  try {
    await ElMessageBox.confirm(`确定将「${row.name}」的密码重置为 123456 吗？`, '重置密码', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const res = await axios.put(`/api/teacher/resetPassword/${row.id}`)
  if (res.data.code === 200) ElMessage.success(res.data.data)
  else ElMessage.error(res.data.msg || '重置失败')
}

const deleteTeacher = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除教师「${row.name}」吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const res = await axios.delete(`/api/teacher/delete/${row.id}`)
  if (res.data.code === 200) {
    ElMessage.success('删除成功')
    loadData()
  } else {
    ElMessage.error(res.data.msg || '删除失败')
  }
}

onMounted(() => {
  loadData()
  loadClasses()
})
</script>

<style scoped>
.form-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}
</style>
