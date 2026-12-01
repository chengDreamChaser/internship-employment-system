<template>
  <div>
    <el-card>
      <!-- 只有管理员才能看到发布按钮 -->
      <el-button v-if="isAdmin" type="primary" @click="dialogVisible = true" style="margin-bottom: 20px;">发布新公告</el-button>
      
      <el-table :data="tableData" border>
        <el-table-column prop="title" label="公告标题" />
        <el-table-column prop="content" label="公告内容" show-overflow-tooltip />
        <el-table-column prop="createTime" label="发布时间" width="200" />
        
        <!-- 只有管理员才能删除 -->
        <el-table-column v-if="isAdmin" label="操作" width="100">
          <template #default="scope">
            <el-button type="danger" size="small" @click="deleteNotice(scope.row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 弹窗 -->
    <el-dialog v-model="dialogVisible" title="发布公告" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="form.title" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveNotice">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const isAdmin = localStorage.getItem('userRole') === 'admin'
const tableData = ref([])
const dialogVisible = ref(false)
const form = reactive({ title: '', content: '' })

const loadData = async () => {
  const res = await axios.get('http://localhost:8080/notice/list')
  if (res.data.code === 200) {
    tableData.value = res.data.data
  }
}

const saveNotice = async () => {
  if(!form.title || !form.content) return ElMessage.warning('请填写完整')
  const res = await axios.post('http://localhost:8080/notice/add', form)
  if (res.data.code === 200) {
    ElMessage.success('发布成功')
    dialogVisible.value = false
    form.title = ''
    form.content = ''
    loadData()
  }
}

const deleteNotice = async (id) => {
  if(confirm('确定要删除该公告吗？')) {
    const res = await axios.delete(`http://localhost:8080/notice/delete/${id}`)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      loadData()
    }
  }
}

onMounted(() => loadData())
</script>