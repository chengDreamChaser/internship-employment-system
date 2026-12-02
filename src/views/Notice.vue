<template>
  <div>
    <!-- 顶部操作区（只有管理员能看到） -->
    <el-card style="margin-bottom: 20px;" v-if="isAdmin">
      <el-form :inline="true">
        <el-form-item label="标题">
          <el-input v-model="searchTitle" placeholder="请输入公告标题" clearable @keyup.enter="handleSearch"></el-input>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="searchImportant" placeholder="全部" clearable style="width: 130px;">
            <el-option label="全部" :value="null"></el-option>
            <el-option label="重要通知" :value="1"></el-option>
            <el-option label="普通公告" :value="0"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="success" @click="openAddDialog">发布新公告</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>系统公告</span>
          <el-tag type="info" size="small">共 {{ total }} 条</el-tag>
        </div>
      </template>

      <el-table :data="tableData" border style="width: 100%">
        <el-table-column label="标题" min-width="260">
          <template #default="scope">
            <el-tag v-if="scope.row.important === 1" type="danger" size="small" effect="dark" style="margin-right: 6px;">置顶</el-tag>
            <span class="notice-title" @click="openDetail(scope.row)">{{ scope.row.title }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="公告内容" show-overflow-tooltip min-width="300" />
        <el-table-column prop="createTime" label="发布时间" width="200">
          <template #default="scope">{{ formatTime(scope.row.createTime) }}</template>
        </el-table-column>

        <el-table-column v-if="isAdmin" label="操作" width="260" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="openEditDialog(scope.row)">编辑</el-button>
            <el-button size="small" @click="toggleImportant(scope.row)">
              {{ scope.row.important === 1 ? '取消置顶' : '置顶' }}
            </el-button>
            <el-button type="danger" size="small" @click="deleteNotice(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="isAdmin" style="margin-top: 20px; display: flex; justify-content: flex-end;">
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

    <!-- 发布 / 修改弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '修改公告' : '发布新公告'" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="8" placeholder="请输入公告内容" />
        </el-form-item>
        <el-form-item label="重要程度">
          <el-radio-group v-model="form.important">
            <el-radio :value="0">普通公告</el-radio>
            <el-radio :value="1">重要通知（置顶显示）</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveNotice">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" :title="detail.title" width="600px">
      <div class="detail-meta">
        <el-tag v-if="detail.important === 1" type="danger" size="small">重要通知</el-tag>
        <span>发布时间：{{ formatTime(detail.createTime) }}</span>
      </div>
      <div class="detail-content">{{ detail.content }}</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const isAdmin = localStorage.getItem('userRole') === 'admin'

const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const searchTitle = ref('')
const searchImportant = ref(null)

const dialogVisible = ref(false)
const detailVisible = ref(false)
const saving = ref(false)
const detail = reactive({ title: '', content: '', important: 0, createTime: '' })

const form = reactive({
  id: null,
  title: '',
  content: '',
  important: 0
})

const formatTime = (t) => (t ? String(t).replace('T', ' ').substring(0, 19) : '')

// 管理员走分页接口，学生走 list 接口
const loadData = async () => {
  loading.value = true
  try {
    if (isAdmin) {
      const res = await axios.get('/api/notice/page', {
        params: {
          pageNum: pageNum.value,
          pageSize: pageSize.value,
          title: searchTitle.value || undefined,
          important: searchImportant.value
        }
      })
      if (res.data.code === 200) {
        tableData.value = res.data.data.records
        total.value = res.data.data.total
      }
    } else {
      const res = await axios.get('/api/notice/list')
      if (res.data.code === 200) {
        tableData.value = res.data.data
        total.value = res.data.data.length
      }
    }
  } catch (error) {
    ElMessage.error('加载公告失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pageNum.value = 1
  loadData()
}

const openAddDialog = () => {
  Object.assign(form, { id: null, title: '', content: '', important: 0 })
  dialogVisible.value = true
}

const openEditDialog = (row) => {
  Object.assign(form, { id: row.id, title: row.title, content: row.content, important: row.important })
  dialogVisible.value = true
}

const openDetail = (row) => {
  Object.assign(detail, {
    title: row.title,
    content: row.content,
    important: row.important,
    createTime: row.createTime
  })
  detailVisible.value = true
}

const saveNotice = async () => {
  if (!form.title || !form.content) return ElMessage.warning('请填写完整')
  saving.value = true
  try {
    let res
    if (form.id) {
      res = await axios.put('/api/notice/update', form)
    } else {
      res = await axios.post('/api/notice/add', form)
    }
    if (res.data.code === 200) {
      ElMessage.success(form.id ? '修改成功' : '发布成功')
      dialogVisible.value = false
      loadData()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } finally {
    saving.value = false
  }
}

const toggleImportant = async (row) => {
  const target = row.important === 1 ? 0 : 1
  const res = await axios.put(`/api/notice/important/${row.id}`, null, { params: { important: target } })
  if (res.data.code === 200) {
    ElMessage.success(res.data.data)
    loadData()
  } else {
    ElMessage.error(res.data.msg || '操作失败')
  }
}

const deleteNotice = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const res = await axios.delete(`/api/notice/delete/${row.id}`)
  if (res.data.code === 200) {
    ElMessage.success('删除成功')
    loadData()
  } else {
    ElMessage.error(res.data.msg || '删除失败')
  }
}

onMounted(() => loadData())
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: bold;
}
.notice-title {
  color: #409eff;
  cursor: pointer;
}
.notice-title:hover {
  text-decoration: underline;
}
.detail-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #909399;
  font-size: 13px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}
.detail-content {
  white-space: pre-wrap;
  line-height: 1.9;
  color: #303133;
  font-size: 14px;
}
</style>
