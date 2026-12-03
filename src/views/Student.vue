<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="学生姓名">
          <el-input
          v-model="searchKeyword"
          placeholder="姓名 / 学号"
          clearable
          @keyup.enter="handleSearch"
          style="width: 200px"
        />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="success" @click="openAddDialog">新增学生</el-button>
          <!-- 批量导入按钮 -->
          <el-button type="warning" @click="triggerUpload">批量导入</el-button>
          <!-- 隐藏的文件上传框 -->
          <input type="file" ref="fileInput" @change="handleFileUpload" accept=".xlsx, .xls" style="display: none;" />
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table :data="tableData" border style="width: 100%">
        <el-table-column prop="studentNo" label="学号" width="150" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="gender" label="性别" width="80">
          <template #default="scope">{{ scope.row.gender === 1 ? '男' : '女' }}</template>
        </el-table-column>
        <el-table-column prop="major" label="专业" />
        <el-table-column prop="className" label="班级" />
        <el-table-column prop="phone" label="手机号" width="150">
          <template #default="scope">
            <span v-if="scope.row.phone">{{ scope.row.phone }}</span>
            <el-tag v-else type="info" size="small">未填写</el-tag>
            <el-tag v-if="scope.row.pendingPhone" type="warning" size="small" style="margin-left: 4px;">
              待审核
            </el-tag>
          </template>
        </el-table-column>

        <!-- 操作列 -->
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="editStudent(scope.row)">编辑</el-button>
            <el-button type="warning" size="small" @click="resetPassword(scope.row)">重置密码</el-button>
            <el-button type="danger" size="small" @click="deleteStudent(scope.row)">删除</el-button>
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

    <!-- 弹窗（新增/编辑） -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑学生信息' : '新增学生信息'" width="540px" @closed="formRef?.clearValidate()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="学号" prop="studentNo">
          <el-input v-model="form.studentNo" :disabled="!!form.id" placeholder="请输入学号" maxlength="20" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入姓名" maxlength="20" />
        </el-form-item>
        <el-form-item label="性别">
          <el-select v-model="form.gender" style="width: 100%;">
            <el-option label="男" :value="1" />
            <el-option label="女" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="专业">
          <el-select
            v-model="form.major"
            placeholder="请选择或输入专业"
            filterable
            allow-create
            default-first-option
            clearable
            style="width: 100%;"
          >
            <el-option v-for="m in majorOptions" :key="m" :label="m" :value="m" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级" prop="className">
          <el-select
            v-model="form.className"
            placeholder="请选择或输入班级，如 计科1班"
            filterable
            allow-create
            default-first-option
            clearable
            style="width: 100%;"
            @change="onClassChange"
          >
            <el-option v-for="c in classOptions" :key="c" :label="c" :value="c" />
          </el-select>
          <div class="form-tip">“一班 / 1班 / 计科一班”会自动统一为“计科1班”</div>
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input
            v-model="form.phone"
            placeholder="11 位手机号，或 027-12345678"
            maxlength="15"
            show-word-limit
            clearable
            @input="onPhoneInput"
          />
          <div class="form-tip">可留空；只允许数字和横杠，手机号必须 11 位且以 1[3-9] 开头</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveStudent">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as XLSX from 'xlsx'

const searchKeyword = ref('')
const tableData = ref([])
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)

const dialogVisible = ref(false)
const fileInput = ref(null)
const saving = ref(false)
const formRef = ref(null)

const classOptions = ref([])
const majorOptions = ref([])

const form = reactive({
  id: null, studentNo: '', name: '', gender: 1, major: '', className: '', phone: ''
})

/* ============ 手机号校验规则 ============ */
const cleanPhone = (v) => (v || '').replace(/[\s()（）\-－.]/g, '')
const isMobile = (v) => /^1[3-9]\d{9}$/.test(v)
const isLandline = (v) => /^0\d{9,11}$/.test(v) || /^0\d{2,3}-?\d{7,8}$/.test(v)

const validatePhone = (rule, value, callback) => {
  // 允许为空
  if (!value || !value.trim()) return callback()
  const raw = value.trim()
  const cleaned = cleanPhone(raw)
  if (!cleaned) return callback()
  if (isMobile(cleaned) || isLandline(raw)) {
    return callback()
  }
  if (/[^\d\s()（）\-－.]/.test(raw)) {
    return callback(new Error('手机号只能包含数字和横杠'))
  }
  if (cleaned.length === 11 && !isMobile(cleaned)) {
    return callback(new Error('手机号需以 13-19 开头'))
  }
  if (cleaned.length !== 11 && cleaned.length < 10) {
    return callback(new Error('手机号应为 11 位，固定电话请填区号如 027-12345678'))
  }
  return callback(new Error('手机号格式不正确'))
}

const rules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^[0-9A-Za-z_-]{4,20}$/, message: '学号为 4-20 位数字/字母', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度为 2-20 个字', trigger: 'blur' }
  ],
  className: [
    { required: true, message: '请选择或输入班级', trigger: 'change' }
  ],
  phone: [
    { validator: validatePhone, trigger: 'blur' }
  ]
}

// 输入时就过滤非法字符，只允许数字和横杠
const onPhoneInput = (val) => {
  const filtered = (val || '').replace(/[^\d\-]/g, '')
  if (filtered !== val) {
    form.phone = filtered
  }
}

// 选完班级提示标准化后的写法
const onClassChange = (val) => {
  if (!val) return
  if (/[一二三四五六七八九十]/.test(val) || /[（）()\s第]/.test(val)) {
    ElMessage.info('保存后会自动统一为“计科1班”这类写法')
  }
}

const loadOptions = async () => {
  try {
    const [cls, maj] = await Promise.all([
      axios.get('/api/options/classes'),
      axios.get('/api/options/majors')
    ])
    if (cls.data.code === 200) classOptions.value = cls.data.data
    if (maj.data.code === 200) majorOptions.value = maj.data.data
  } catch (e) {
    // 下拉选项失败不影响主流程
  }
}

const loadData = async () => {
  const res = await axios.get('/api/student/page', {
    params: {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      // 一个关键词同时按姓名和学号模糊匹配
      name: searchKeyword.value || undefined,
      studentNo: searchKeyword.value || undefined
    }
  })
  if (res.data.code === 200) {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  }
}

const handleSearch = () => {
  pageNum.value = 1
  loadData()
}

const openAddDialog = () => {
  Object.assign(form, { id: null, studentNo: '', name: '', gender: 1, major: '', className: '', phone: '' })
  dialogVisible.value = true
}

const editStudent = (row) => {
  Object.assign(form, row)
  dialogVisible.value = true
}

const saveStudent = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = { ...form, phone: cleanPhone(form.phone) || '' }
    let res
    if (form.id) {
      res = await axios.put('/api/student/update', payload)
    } else {
      res = await axios.post('/api/student/add', payload)
    }
    if (res.data.code === 200) {
      ElMessage.success(res.data.data || (form.id ? '修改成功' : '新增成功'))
      dialogVisible.value = false
      loadData()
      loadOptions()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } finally {
    saving.value = false
  }
}

const deleteStudent = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要删除学生「${row.name}（${row.studentNo}）」吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const res = await axios.delete(`/api/student/delete/${row.id}`)
  if (res.data.code === 200) {
    ElMessage.success('删除成功')
    loadData()
  } else {
    ElMessage.error(res.data.msg || '删除失败')
  }
}

// 重置密码
const resetPassword = async (row) => {
  try {
    await ElMessageBox.confirm(`确定将该学生的登录密码重置为 123456 吗？`, '重置密码', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    const res = await axios.put(`/api/student/resetPassword/${row.id}`)
    if (res.data.code === 200) {
      ElMessage.success('密码重置成功')
    } else {
      ElMessage.error(res.data.msg || '重置失败')
    }
  } catch (error) {
    ElMessage.error('网络请求失败')
  }
}

// =========== 批量导入逻辑 ===========
const triggerUpload = () => {
  fileInput.value.click()
}

const handleFileUpload = (event) => {
  const file = event.target.files[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = async (e) => {
    try {
      const data = new Uint8Array(e.target.result)
      const workbook = XLSX.read(data, { type: 'array' })
      const worksheet = workbook.Sheets[workbook.SheetNames[0]]

      const results = XLSX.utils.sheet_to_json(worksheet)

      if (results.length === 0) {
        ElMessage.warning('Excel 中没有数据')
        return
      }

      const studentList = results.map(row => ({
        studentNo: (row['学号'] || row.studentNo || '').toString().trim(),
        name: (row['姓名'] || row.name || '').toString().trim(),
        gender: row['性别'] === '女' ? 2 : 1,
        major: row['专业'] || row.major || '',
        className: row['班级'] || row.className || '',
        phone: cleanPhone(String(row['手机号'] || row.phone || ''))
      })).filter(s => s.studentNo && s.name)

      const res = await axios.post('/api/student/batchAdd', studentList)
      if (res.data.code === 200) {
        ElMessage.success(res.data.data)
        loadData()
        loadOptions()
      } else {
        ElMessage.error(res.data.msg || '导入失败')
      }
    } catch (error) {
      ElMessage.error('文件解析失败，请检查格式')
      console.error(error)
    }
    event.target.value = ''
  }
  reader.readAsArrayBuffer(file)
}

onMounted(() => {
  loadData()
  loadOptions()
})
</script>

<style scoped>
.form-tip {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #909399;
}
</style>
