<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="学号">
          <el-input v-model="searchNo" placeholder="请输入学号" clearable></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table :data="tableData" border style="width: 100%">
        <el-table-column prop="studentNo" label="学号" width="150" />
        <el-table-column prop="companyName" label="实习企业" />
        <el-table-column prop="position" label="实习岗位" />
        <el-table-column prop="startDate" label="开始日期" width="150" />
        <el-table-column prop="rejectReason" label="驳回原因" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === 0 ? 'warning' : (scope.row.status === 1 ? 'success' : 'danger')">
              {{ scope.row.status === 0 ? '待审核' : (scope.row.status === 1 ? '已通过' : '已驳回') }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="scope">
            <!-- 如果状态不是 0（待审核），按钮置灰（disabled） -->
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
import { ElMessage } from 'element-plus'

const searchNo = ref('')
const tableData = ref([])
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)

const rejectDialogVisible = ref(false)
const rejectReason = ref('')
const currentAuditId = ref(null)

const loadData = async () => {
  const res = await axios.get('http://localhost:8080/internship/page', {
    params: { pageNum: pageNum.value, pageSize: pageSize.value, studentNo: searchNo.value }
  })
  if (res.data.code === 200) {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  }
}

const audit = async (id, status) => {
  try {
    const res = await axios.put(`http://localhost:8080/internship/audit/${id}?status=${status}`)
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
    const url = `http://localhost:8080/internship/audit/${currentAuditId.value}?status=2&rejectReason=${encodeURIComponent(rejectReason.value)}`
    const res = await axios.put(url)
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