<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="学生姓名">
          <el-input v-model="searchName" placeholder="请输入姓名" clearable></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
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
        <el-table-column prop="phone" label="手机号" width="150" />
        
        <!-- 操作列 -->
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="editStudent(scope.row)">编辑</el-button>
            <el-button type="warning" size="small" @click="resetPassword(scope.row.id)">重置密码</el-button>
            <el-button type="danger" size="small" @click="deleteStudent(scope.row.id)">删除</el-button>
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
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑学生信息' : '新增学生信息'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="学号"><el-input v-model="form.studentNo" :disabled="!!form.id" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="性别">
          <el-select v-model="form.gender" style="width: 100%;">
            <el-option label="男" :value="1" />
            <el-option label="女" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="专业"><el-input v-model="form.major" /></el-form-item>
        <el-form-item label="班级"><el-input v-model="form.className" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveStudent">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import * as XLSX from 'xlsx'

const searchName = ref('')
const tableData = ref([])
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)

const dialogVisible = ref(false)
const fileInput = ref(null)

const form = reactive({
  id: null, studentNo: '', name: '', gender: 1, major: '', className: '', phone: ''
})

const loadData = async () => {
  const res = await axios.get('http://localhost:8080/student/page', {
    params: { pageNum: pageNum.value, pageSize: pageSize.value, name: searchName.value }
  })
  if (res.data.code === 200) {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  }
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
  let res
  if (form.id) {
    res = await axios.put('http://localhost:8080/student/update', form)
  } else {
    res = await axios.post('http://localhost:8080/student/add', form)
  }
  if (res.data.code === 200) {
    ElMessage.success(form.id ? '修改成功' : '新增成功')
    dialogVisible.value = false
    loadData()
  } else {
    ElMessage.error(res.data.msg || '操作失败')
  }
}

const deleteStudent = async (id) => {
  if (confirm('确定要删除这位学生吗？')) {
    const res = await axios.delete(`http://localhost:8080/student/delete/${id}`)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      loadData()
    }
  }
}

// 新增：重置密码
const resetPassword = async (id) => {
  if (confirm('确定要重置该学生的登录密码为 123456 吗？')) {
    try {
      const res = await axios.put(`http://localhost:8080/student/resetPassword/${id}`)
      if (res.data.code === 200) {
        ElMessage.success('密码重置成功')
      } else {
        ElMessage.error(res.data.msg || '重置失败')
      }
    } catch (error) {
      ElMessage.error('网络请求失败')
    }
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
        phone: row['手机号'] || row.phone || ''
      })).filter(s => s.studentNo && s.name)

      const res = await axios.post('http://localhost:8080/student/batchAdd', studentList)
      if (res.data.code === 200) {
        ElMessage.success(res.data.data)
        loadData()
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
})
</script>