<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="学号">
          <el-input v-model="searchNo" placeholder="姓名 / 学号" clearable @keyup.enter="handleSearch" style="width: 180px"></el-input>
        </el-form-item>
        <el-form-item label="企业">
          <el-input v-model="searchCompany" placeholder="模糊匹配企业名称" clearable @keyup.enter="handleSearch"></el-input>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchStatus" placeholder="全部" clearable style="width: 120px;">
            <el-option label="全部" :value="null"></el-option>
            <el-option label="待审核" :value="0"></el-option>
            <el-option label="已通过" :value="1"></el-option>
            <el-option label="已驳回" :value="2"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="warning" @click="exportExcel">导出报表</el-button>
          <el-button
            type="success"
            :disabled="selectedIds.length === 0"
            @click="batchAudit"
          >
            批量通过 ({{ selectedIds.length }})
          </el-button>
        </el-form-item>
      </el-form>

      <el-divider content-position="left">Excel 批量导入</el-divider>
      <el-form :inline="true">
        <el-form-item>
          <el-button @click="downloadTemplate">下载导入模板</el-button>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="importing" @click="triggerUpload">导入 Excel</el-button>
          <input type="file" ref="fileInput" @change="handleImport" accept=".xlsx,.xls" style="display: none;" />
        </el-form-item>
        <el-form-item v-if="importResult">
          <el-tag type="success">成功 {{ importResult.success }} 条</el-tag>
          <el-tag type="warning" style="margin-left: 8px;">跳过 {{ importResult.skip }} 条</el-tag>
        </el-form-item>
      </el-form>
      <el-alert
        v-if="importResult && importResult.errors && importResult.errors.length"
        type="warning"
        :closable="false"
        show-icon
        style="margin-top: 6px;"
      >
        <template #title>以下行未导入：</template>
        <div v-for="(e, i) in importResult.errors" :key="i" style="font-size: 13px;">{{ e }}</div>
      </el-alert>
    </el-card>

    <el-card>
      <el-table
        :data="tableData"
        border
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" :selectable="checkSelectable" />
        <el-table-column prop="studentNo" label="学号" width="130" />
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="phone" label="电话" width="130" />
        <el-table-column prop="companyName" label="就业企业" min-width="180" />
        <el-table-column prop="position" label="就业岗位" min-width="140" />
        <el-table-column prop="salary" label="薪资" width="110" />
        <el-table-column prop="signDate" label="签约日期" width="120" />
        <el-table-column prop="rejectReason" label="驳回原因" width="150" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === 0 ? 'warning' : (scope.row.status === 1 ? 'success' : 'danger')">
              {{ statusLabel(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="220" fixed="right">
          <template #default="scope">
            <el-button type="success" size="small" @click="audit(scope.row.id, 1)" :disabled="scope.row.status !== 0">通过</el-button>
            <el-button type="danger" size="small" @click="openRejectDialog(scope.row.id)" :disabled="scope.row.status !== 0">驳回</el-button>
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

    <!-- 驳回弹窗 -->
    <el-dialog v-model="rejectDialogVisible" title="填写驳回原因" width="400px">
      <el-input v-model="rejectReason" type="textarea" :rows="3" placeholder="请输入驳回原因" />
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="submitReject">确定驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as XLSX from 'xlsx'

const searchNo = ref('')
const searchCompany = ref('')
const searchStatus = ref(null)
const tableData = ref([])
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)
const selectedIds = ref([])

const rejectDialogVisible = ref(false)
const rejectReason = ref('')
const currentAuditId = ref(null)

// 导入相关
const fileInput = ref(null)
const importing = ref(false)
const importResult = ref(null)

const statusLabel = (s) => (s === 0 ? '待审核' : s === 1 ? '已通过' : s === 2 ? '已驳回' : '-')

const checkSelectable = (row) => row.status === 0

const handleSelectionChange = (val) => {
  selectedIds.value = val.map((item) => item.id)
}

const handleSearch = () => {
  pageNum.value = 1
  loadData()
}

const loadData = async () => {
  const res = await axios.get('/api/employment/page', {
    params: {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: searchNo.value || undefined,
      companyName: searchCompany.value || undefined,
      status: searchStatus.value
    }
  })
  if (res.data.code === 200) {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  }
}

// 导出报表
const exportExcel = () => {
  openWithToken('/api/employment/export')
}

// 下载导入模板
const downloadTemplate = () => {
  openWithToken('/api/employment/template')
}

// 选择文件
const triggerUpload = () => {
  fileInput.value.click()
}

// 用 xlsx 先在浏览器里读一遍：如果用户上传的是“导出报表”那种带状态列的格式，也能兼容
const handleImport = async (event) => {
  const file = event.target.files[0]
  if (!file) return
  importing.value = true
  importResult.value = null
  try {
    // 简单校验表头，给用户更友好的提示
    const buffer = await file.arrayBuffer()
    const wb = XLSX.read(buffer, { type: 'array' })
    const sheet = wb.Sheets[wb.SheetNames[0]]
    const header = XLSX.utils.sheet_to_json(sheet, { header: 1, range: 0 })[0] || []
    if (!header.includes('学号') || !header.includes('就业企业')) {
      ElMessage.warning('表头需包含“学号”和“就业企业”两列，请使用下载的模板')
      return
    }

    const form = new FormData()
    form.append('file', file)
    const res = await axios.post('/api/employment/import', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data.code === 200) {
      importResult.value = res.data.data
      ElMessage.success(`导入完成：成功 ${res.data.data.success} 条，跳过 ${res.data.data.skip} 条`)
      pageNum.value = 1
      loadData()
    } else {
      ElMessage.error(res.data.msg || '导入失败')
    }
  } catch (error) {
    ElMessage.error('导入失败，请检查文件格式')
  } finally {
    importing.value = false
    event.target.value = ''
  }
}

// 批量审核
const batchAudit = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要将选中的 ${selectedIds.value.length} 条记录全部审核通过吗？`,
      '批量审核',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  const res = await axios.put('/api/employment/batchAudit', selectedIds.value)
  if (res.data.code === 200) {
    ElMessage.success(res.data.data)
    loadData()
  } else {
    ElMessage.error(res.data.msg || '批量审核失败')
  }
}

const audit = async (id, status) => {
  try {
    const res = await axios.put(`/api/employment/audit/${id}`, null, { params: { status } })
    if (res.data.code === 200) {
      ElMessage.success('审核通过')
      loadData()
    } else {
      ElMessage.error(res.data.msg || '审核失败')
    }
  } catch (error) {
    ElMessage.error('请求后台失败')
  }
}

const openRejectDialog = (id) => {
  currentAuditId.value = id
  rejectReason.value = ''
  rejectDialogVisible.value = true
}

const submitReject = async () => {
  if (!rejectReason.value.trim()) return ElMessage.warning('请填写驳回原因')
  try {
    const res = await axios.put(`/api/employment/audit/${currentAuditId.value}`, null, {
      params: { status: 2, rejectReason: rejectReason.value }
    })
    if (res.data.code === 200) {
      ElMessage.success('已驳回')
      rejectDialogVisible.value = false
      loadData()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } catch (error) {
    ElMessage.error('请求后台失败')
  }
}

onMounted(() => {
  loadData()
})
</script>
