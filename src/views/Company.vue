<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="企业名称">
          <el-input v-model="searchName" placeholder="请输入企业名称" clearable @keyup.enter="handleSearch"></el-input>
        </el-form-item>
        <el-form-item label="城市">
          <el-select v-model="searchCity" placeholder="全部" clearable filterable style="width: 130px">
            <el-option v-for="c in cityList" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="success" @click="openAddDialog">新增企业</el-button>
          <el-button type="warning" @click="exportExcel">导出名录</el-button>
        </el-form-item>
      </el-form>

      <el-divider content-position="left">批量导入</el-divider>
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
      <el-table :data="tableData" border style="width: 100%">
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="companyName" label="企业名称" min-width="220" />
        <el-table-column prop="contactPerson" label="联系人" width="150" />
        <el-table-column prop="phone" label="联系电话" width="160" />
        <el-table-column prop="city" label="所在城市" width="130">
          <template #default="scope">
            <span v-if="scope.row.city">{{ scope.row.city }}</span>
            <el-tag v-else type="info" size="small">未填写</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="录入时间" width="180">
          <template #default="scope">{{ formatTime(scope.row.createTime) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="180" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="editCompany(scope.row)">编辑</el-button>
            <el-button type="danger" size="small" @click="deleteCompany(scope.row)">删除</el-button>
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

    <!-- 弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑企业' : '新增企业'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="企业名称">
          <el-input v-model="form.companyName" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contactPerson" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="所在城市">
          <AreaSelect
            v-model="form.city"
            tip="选择到市即可，就业去向地图会用到"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCompany">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import AreaSelect from '../components/AreaSelect.vue'

const searchName = ref('')
const searchCity = ref('')
const cityList = ref([])
const fileInput = ref(null)
const importing = ref(false)
const importResult = ref(null)
const tableData = ref([])
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)
const dialogVisible = ref(false)
const saving = ref(false)

const form = reactive({
  id: null,
  companyName: '',
  contactPerson: '',
  phone: '',
  city: ''
})

const formatTime = (t) => (t ? String(t).replace('T', ' ').substring(0, 19) : '')

const loadData = async () => {
  const res = await axios.get('/api/company/page', {
    params: {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      companyName: searchName.value,
      city: searchCity.value || undefined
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
  Object.assign(form, { id: null, companyName: '', contactPerson: '', phone: '', city: '' })
  dialogVisible.value = true
}

const editCompany = (row) => {
  Object.assign(form, row)
  dialogVisible.value = true
}

const saveCompany = async () => {
  if (!form.companyName) return ElMessage.warning('请填写企业名称')
  saving.value = true
  try {
    let res
    if (form.id) {
      res = await axios.put('/api/company/update', form)
    } else {
      res = await axios.post('/api/company/add', form)
    }
    if (res.data.code === 200) {
      ElMessage.success(form.id ? '修改成功' : '新增成功')
      dialogVisible.value = false
      loadData()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } finally {
    saving.value = false
  }
}

const deleteCompany = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要删除企业「${row.companyName}」吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const res = await axios.delete(`/api/company/delete/${row.id}`)
  if (res.data.code === 200) {
    ElMessage.success('删除成功')
    loadData()
  } else {
    ElMessage.error(res.data.msg || '删除失败')
  }
}

// ============ 批量导入 ============
const triggerUpload = () => fileInput.value.click()

const downloadTemplate = () => {
  openWithToken('/api/company/template')
}

const handleImport = async (event) => {
  const file = event.target.files[0]
  if (!file) return
  importing.value = true
  importResult.value = null
  try {
    const form = new FormData()
    form.append('file', file)
    const res = await axios.post('/api/company/import', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data.code === 200) {
      importResult.value = res.data.data
      ElMessage.success(`导入完成：成功 ${res.data.data.success} 条，跳过 ${res.data.data.skip} 条`)
      pageNum.value = 1
      loadData()
      loadCities()
    } else {
      ElMessage.error(res.data.msg || '导入失败')
    }
  } catch (e) {
    ElMessage.error('导入失败，请检查文件格式')
  } finally {
    importing.value = false
    event.target.value = ''
  }
}

const loadCities = async () => {
  try {
    const res = await axios.get('/api/options/cities')
    if (res.data.code === 200) cityList.value = res.data.data
  } catch (e) {}
}

const exportExcel = () => {
  openWithToken('/api/company/export')
}

onMounted(() => {
  loadData()
  loadCities()
})
</script>
