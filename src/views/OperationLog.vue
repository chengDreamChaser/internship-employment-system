<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="操作人">
          <el-input v-model="searchOperator" placeholder="姓名" clearable @keyup.enter="handleSearch" style="width: 140px" />
        </el-form-item>
        <el-form-item label="模块">
          <el-select v-model="searchModule" placeholder="全部" clearable style="width: 150px">
            <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="keyword" placeholder="动作或详情" clearable @keyup.enter="handleSearch" style="width: 180px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table :data="tableData" border style="width: 100%">
        <el-table-column prop="createTime" label="时间" width="180">
          <template #default="scope">{{ formatTime(scope.row.createTime) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="120" />
        <el-table-column prop="role" label="角色" width="100">
          <template #default="scope">
            <el-tag size="small" :type="scope.row.role === 'student' ? 'info' : 'primary'">
              {{ roleLabel(scope.row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="module" label="模块" width="130" />
        <el-table-column prop="action" label="动作" width="160" />
        <el-table-column prop="detail" label="结果" show-overflow-tooltip />
        <el-table-column prop="ip" label="IP" width="140" />
      </el-table>

      <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination
          @size-change="loadData"
          @current-change="loadData"
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :page-sizes="[15, 30, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const searchOperator = ref('')
const searchModule = ref('')
const keyword = ref('')
const tableData = ref([])
const modules = ref([])
const pageNum = ref(1)
const pageSize = ref(15)
const total = ref(0)

const formatTime = (t) => (t ? String(t).replace('T', ' ').substring(0, 19) : '')
const roleLabel = (r) => ({ admin: '管理员', teacher: '教师', student: '学生', system: '系统' }[r] || r)

const loadData = async () => {
  const res = await axios.get('/api/log/page', {
    params: {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      operator: searchOperator.value || undefined,
      module: searchModule.value || undefined,
      keyword: keyword.value || undefined
    }
  })
  if (res.data.code === 200) {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  } else {
    ElMessage.error(res.data.msg || '加载失败')
  }
}

const loadModules = async () => {
  try {
    const res = await axios.get('/api/log/modules')
    if (res.data.code === 200) modules.value = res.data.data
  } catch (e) {}
}

const handleSearch = () => {
  pageNum.value = 1
  loadData()
}

const resetSearch = () => {
  searchOperator.value = ''
  searchModule.value = ''
  keyword.value = ''
  pageNum.value = 1
  loadData()
}

onMounted(() => {
  loadData()
  loadModules()
})
</script>
