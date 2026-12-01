<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <h3>学生信息修改审核</h3>
        </div>
      </template>

      <el-table :data="tableData" border style="width: 100%" v-loading="loading">
        <el-table-column prop="studentNo" label="学号" width="150" />
        <el-table-column prop="name" label="姓名" width="120" />
        
        <el-table-column label="原手机号" width="180">
          <template #default="scope">
            <span style="color: #999;">{{ scope.row.phone || '未填写' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="申请修改为" width="180">
          <template #default="scope">
            <span style="color: #E6A23C; font-weight: bold;">{{ scope.row.pendingPhone }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="220" fixed="right">
          <template #default="scope">
            <el-button type="success" size="small" @click="passAudit(scope.row.id)">审核通过</el-button>
            <el-button type="danger" size="small" @click="rejectAudit(scope.row.id)">驳回申请</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="tableData.length === 0 && !loading" description="暂无待审核的修改申请" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const tableData = ref([])
const loading = ref(false)

const loadData = async () => {
  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/student/auditList')
    if (res.data.code === 200) {
      tableData.value = res.data.data
    }
  } catch (error) {
    ElMessage.error('加载审核列表失败')
  } finally {
    loading.value = false
  }
}

const passAudit = async (id) => {
  try {
    const res = await axios.put(`http://localhost:8080/student/auditPass/${id}`)
    if (res.data.code === 200) {
      ElMessage.success('审核通过')
      loadData() // 重新请求列表，刚才那条会消失
    } else {
      ElMessage.error(res.data.msg || '审核失败')
    }
  } catch (error) {
    ElMessage.error('网络请求失败')
  }
}

const rejectAudit = async (id) => {
  try {
    const res = await axios.put(`http://localhost:8080/student/auditReject/${id}`)
    if (res.data.code === 200) {
      ElMessage.success('已驳回')
      loadData() // 重新请求列表，刚才那条会消失
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } catch (error) {
    ElMessage.error('网络请求失败')
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.card-header { font-weight: bold; }
</style>