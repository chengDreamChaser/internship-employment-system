<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="操作人">
          <el-input v-model="searchOperator" placeholder="姓名 / 学号" clearable @keyup.enter="handleSearch" style="width: 160px" />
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

      <!-- 超级管理员专属：删除操作 -->
      <el-divider content-position="left">
        <span style="font-size: 13px; color: #909399;">日志维护（仅超级管理员）</span>
      </el-divider>
      <el-form :inline="true">
        <el-form-item>
          <el-button
            type="danger"
            plain
            :disabled="selectedIds.length === 0"
            @click="deleteSelected"
          >
            删除选中{{ selectedIds.length ? `(${selectedIds.length})` : '' }}
          </el-button>
        </el-form-item>
        <el-form-item>
          <el-select v-model="clearDays" style="width: 160px">
            <el-option label="清理 7 天前" :value="7" />
            <el-option label="清理 30 天前" :value="30" />
            <el-option label="清理 90 天前" :value="90" />
            <el-option label="清空全部" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="danger" @click="clearLogs">执行清理</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table
        :data="tableData"
        border
        style="width: 100%"
        @selection-change="onSelectionChange"
      >
        <el-table-column type="selection" width="50" />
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
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="scope">
            <el-popconfirm
              title="确定删除这条日志吗？"
              confirm-button-text="删除"
              cancel-button-text="取消"
              confirm-button-type="danger"
              @confirm="deleteOne(scope.row)"
            >
              <template #reference>
                <el-button type="danger" link size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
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
import { ElMessage, ElMessageBox } from 'element-plus'

const searchOperator = ref('')
const searchModule = ref('')
const keyword = ref('')
const tableData = ref([])
const modules = ref([])
const pageNum = ref(1)
const pageSize = ref(15)
const total = ref(0)

const selectedIds = ref([])
const clearDays = ref(30)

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

// ============ 删除 ============
const onSelectionChange = (rows) => {
  selectedIds.value = rows.map((r) => r.id)
}

const deleteOne = async (row) => {
  try {
    const res = await axios.delete(`/api/log/delete/${row.id}`)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      if (tableData.value.length === 1 && pageNum.value > 1) pageNum.value--
      loadData()
    } else {
      ElMessage.error(res.data.msg || '删除失败')
    }
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

const deleteSelected = async () => {
  if (selectedIds.value.length === 0) return
  try {
    await ElMessageBox.confirm(
      `确定删除选中的 ${selectedIds.value.length} 条日志吗？`,
      '批量删除',
      { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    const res = await axios.delete('/api/log/deleteBatch', { data: selectedIds.value })
    if (res.data.code === 200) {
      ElMessage.success(res.data.msg || '删除成功')
      pageNum.value = 1
      loadData()
    } else {
      ElMessage.error(res.data.msg || '删除失败')
    }
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

const clearLogs = async () => {
  const label = clearDays.value === 0 ? '全部日志' : `${clearDays.value} 天前的日志`
  try {
    await ElMessageBox.confirm(
      `确定清空${label}吗？此操作不可恢复。`,
      '清空日志',
      { type: 'warning', confirmButtonText: '确定清空', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    const res = await axios.delete('/api/log/clear', {
      params: { beforeDays: clearDays.value === 0 ? undefined : clearDays.value }
    })
    if (res.data.code === 200) {
      ElMessage.success(res.data.msg || '清理完成')
      pageNum.value = 1
      loadData()
    } else {
      ElMessage.error(res.data.msg || '清理失败')
    }
  } catch (e) {
    ElMessage.error('清理失败')
  }
}

onMounted(() => {
  loadData()
  loadModules()
})
</script>
