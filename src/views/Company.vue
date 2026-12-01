<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="企业名称">
          <el-input v-model="searchName" placeholder="请输入企业名称" clearable></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
          <el-button type="success" @click="openAddDialog">新增企业</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table :data="tableData" border style="width: 100%">
        <el-table-column prop="companyName" label="企业名称" />
        <el-table-column prop="contactPerson" label="联系人" width="150" />
        <el-table-column prop="phone" label="联系电话" width="180" />
        <el-table-column prop="createTime" label="录入时间" width="200" />
        
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="editCompany(scope.row)">编辑</el-button>
            <el-button type="danger" size="small" @click="deleteCompany(scope.row.id)">删除</el-button>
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
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveCompany">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const searchName = ref('')
const tableData = ref([])
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)
const dialogVisible = ref(false)

const form = reactive({
  id: null,
  companyName: '',
  contactPerson: '',
  phone: ''
})

const loadData = async () => {
  const res = await axios.get('http://localhost:8080/company/page', {
    params: {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      companyName: searchName.value
    }
  })
  if (res.data.code === 200) {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  }
}

const openAddDialog = () => {
  form.id = null
  form.companyName = ''
  form.contactPerson = ''
  form.phone = ''
  dialogVisible.value = true
}

const editCompany = (row) => {
  Object.assign(form, row)
  dialogVisible.value = true
}

const saveCompany = async () => {
  let res
  if (form.id) {
    res = await axios.put('http://localhost:8080/company/update', form)
  } else {
    res = await axios.post('http://localhost:8080/company/add', form)
  }
  if (res.data.code === 200) {
    ElMessage.success(form.id ? '修改成功' : '新增成功')
    dialogVisible.value = false
    loadData()
  }
}

const deleteCompany = async (id) => {
  if (confirm('确定要删除该企业吗？')) {
    const res = await axios.delete(`http://localhost:8080/company/delete/${id}`)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      loadData()
    }
  }
}

onMounted(() => {
  loadData()
})
</script>