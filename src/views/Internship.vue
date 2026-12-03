<template>
  <div>
    <!-- 到期提醒 -->
    <el-alert
      v-if="expiring.length > 0"
      type="warning"
      :closable="false"
      show-icon
      style="margin-bottom: 16px;"
    >
      <template #title>实习到期提醒（{{ expiring.length }} 条）</template>
      <div class="expiring-list">
        <el-tag
          v-for="e in expiring"
          :key="e.id"
          :type="e.daysLeft <= 2 ? 'danger' : 'warning'"
          size="small"
          effect="plain"
          @click="openTimeline(e.id)"
        >
          {{ e.name }}（{{ e.studentNo }}）· {{ e.companyName }} · 剩余 {{ e.daysLeft }} 天
          <span v-if="!e.summarySubmitted"> · 未交总结</span>
        </el-tag>
      </div>
    </el-alert>

    <el-card style="margin-bottom: 20px;">
      <el-form :inline="true">
        <el-form-item label="学号">
          <el-input v-model="searchNo" placeholder="姓名 / 学号" clearable @keyup.enter="handleSearch" style="width: 180px"></el-input>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="全部" :value="null"></el-option>
            <el-option label="待审核" :value="0"></el-option>
            <el-option label="已通过" :value="1"></el-option>
            <el-option label="已驳回" :value="2"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="warning" @click="exportExcel">导出报表</el-button>
          <el-button type="success" @click="batchAudit" :disabled="selectedIds.length === 0">
            批量通过 ({{ selectedIds.length }})
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table
        :data="tableData"
        border
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" :selectable="checkSelectable" />
        <el-table-column prop="studentNo" label="学号" width="120" />
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="phone" label="电话" width="130" />
        <el-table-column prop="companyName" label="实习企业" min-width="140" />
        <el-table-column prop="position" label="实习岗位" min-width="120" />
        <el-table-column prop="startDate" label="开始" width="110" />
        <el-table-column prop="endDate" label="结束" width="110" />
        <el-table-column label="审核" width="150">
          <template #default="scope">
            <el-tag :type="scope.row.status === 0 ? 'warning' : (scope.row.status === 1 ? 'success' : 'danger')">
              {{ statusLabel(scope.row.status) }}
            </el-tag>
            <div v-if="scope.row.auditor" class="audit-info">
              {{ scope.row.auditor }}
              <span v-if="scope.row.auditTime">· {{ formatDate(scope.row.auditTime) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="总结/成绩" width="150">
          <template #default="scope">
            <div v-if="scope.row.summary" class="summary-ok">已交总结</div>
            <div v-else class="summary-no">未交总结</div>
            <div v-if="scope.row.score" class="score">{{ scope.row.score }} 分 · {{ scope.row.scoreLevel }}</div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="290" fixed="right">
          <template #default="scope">
            <el-button v-if="scope.row.status === 0" type="success" size="small" @click="audit(scope.row.id, 1)">通过</el-button>
            <el-button v-if="scope.row.status === 0" type="danger" size="small" @click="openRejectDialog(scope.row.id)">驳回</el-button>
            <el-button type="primary" size="small" link @click="openTimeline(scope.row.id)">时间线</el-button>
            <el-button
              v-if="scope.row.status === 1 && scope.row.summary"
              type="warning"
              size="small"
              @click="openScoreDialog(scope.row)"
            >评分</el-button>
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
    <el-dialog v-model="rejectDialogVisible" title="填写驳回原因" width="420px">
      <el-input v-model="rejectReason" type="textarea" :rows="3" placeholder="请输入驳回原因" maxlength="200" show-word-limit />
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="submitReject">确定驳回</el-button>
      </template>
    </el-dialog>

    <!-- 评分弹窗 -->
    <el-dialog v-model="scoreDialogVisible" title="实习评分" width="520px">
      <el-form label-width="90px">
        <el-form-item label="学生">
          <span>{{ scoreRow.name }}（{{ scoreRow.studentNo }}）· {{ scoreRow.companyName }}</span>
        </el-form-item>
        <el-form-item label="实习总结">
          <el-input :model-value="scoreRow.summary" type="textarea" :rows="4" readonly />
        </el-form-item>
        <el-form-item label="成绩" required>
          <el-input-number v-model="scoreForm.score" :min="0" :max="100" :step="1" />
          <span class="score-hint">{{ scoreLevel }}</span>
        </el-form-item>
        <el-form-item label="评语">
          <el-input v-model="scoreForm.comment" type="textarea" :rows="3" placeholder="可填写评语" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scoreDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitScore">提交评分</el-button>
      </template>
    </el-dialog>

    <!-- 时间线弹窗 -->
    <el-dialog v-model="timelineVisible" title="实习流程时间线" width="520px">
      <el-timeline v-if="timeline.length">
        <el-timeline-item
          v-for="(item, idx) in timeline"
          :key="idx"
          :timestamp="formatTime(item.time)"
          :type="item.type"
          placement="top"
        >
          <div class="tl-title">{{ item.title }}</div>
          <div class="tl-desc">{{ item.desc }}</div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无记录" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive, computed } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const searchNo = ref('')
const searchStatus = ref(null)
const tableData = ref([])
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)
const selectedIds = ref([])
const expiring = ref([])

const rejectDialogVisible = ref(false)
const rejectReason = ref('')
const currentAuditId = ref(null)

const scoreDialogVisible = ref(false)
const scoreRow = ref({})
const scoreForm = reactive({ score: 90, comment: '' })

const timelineVisible = ref(false)
const timeline = ref([])

const statusLabel = (s) => (s === 0 ? '待审核' : s === 1 ? '已通过' : s === 2 ? '已驳回' : '-')
const formatTime = (t) => (t ? String(t).replace('T', ' ').substring(0, 19) : '')
const formatDate = (t) => (t ? String(t).replace('T', ' ').substring(0, 10) : '')

const scoreLevel = computed(() => {
  const s = scoreForm.score
  if (s >= 90) return '优'
  if (s >= 80) return '良'
  if (s >= 70) return '中'
  if (s >= 60) return '及格'
  return '不及格'
})

const checkSelectable = (row) => row.status === 0

const handleSelectionChange = (val) => {
  selectedIds.value = val.map((item) => item.id)
}

const handleSearch = () => {
  pageNum.value = 1
  loadData()
}

const loadData = async () => {
  const res = await axios.get('/api/internship/page', {
    params: {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: searchNo.value || undefined,
      status: searchStatus.value
    }
  })
  if (res.data.code === 200) {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  }
}

const loadExpiring = async () => {
  try {
    const res = await axios.get('/api/internship/expiring', { params: { days: 7 } })
    if (res.data.code === 200) expiring.value = res.data.data
  } catch (e) {}
}

const exportExcel = () => {
  openWithToken('/api/internship/export')
}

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
  const res = await axios.put('/api/internship/batchAudit', selectedIds.value)
  if (res.data.code === 200) {
    ElMessage.success(res.data.data)
    loadData()
  } else {
    ElMessage.error(res.data.msg || '批量审核失败')
  }
}

const audit = async (id, status) => {
  try {
    const res = await axios.put(`/api/internship/audit/${id}`, null, { params: { status } })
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
    const res = await axios.put(`/api/internship/audit/${currentAuditId.value}`, null, {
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

const openScoreDialog = (row) => {
  scoreRow.value = { ...row }
  scoreForm.score = row.score ? Number(row.score) : 90
  scoreForm.comment = row.scoreComment || ''
  scoreDialogVisible.value = true
}

const submitScore = async () => {
  const res = await axios.put(`/api/internship/score/${scoreRow.value.id}`, {
    score: scoreForm.score,
    comment: scoreForm.comment
  })
  if (res.data.code === 200) {
    ElMessage.success(res.data.data)
    scoreDialogVisible.value = false
    loadData()
  } else {
    ElMessage.error(res.data.msg || '评分失败')
  }
}

const openTimeline = async (id) => {
  const res = await axios.get(`/api/internship/timeline/${id}`)
  if (res.data.code === 200) {
    timeline.value = res.data.data
    timelineVisible.value = true
  } else {
    ElMessage.error(res.data.msg || '加载失败')
  }
}

onMounted(() => {
  loadData()
  loadExpiring()
})
</script>

<style scoped>
.expiring-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
}
.expiring-list .el-tag {
  cursor: pointer;
}
.audit-info {
  margin-top: 2px;
  font-size: 11px;
  color: #909399;
}
.summary-ok {
  font-size: 12px;
  color: #67c23a;
}
.summary-no {
  font-size: 12px;
  color: #f56c6c;
}
.score {
  font-size: 12px;
  font-weight: 600;
  color: #e6a23c;
}
.score-hint {
  margin-left: 10px;
  font-weight: 700;
  color: #409eff;
}
.tl-title {
  font-size: 14px;
  font-weight: 600;
  color: #1e3c72;
}
.tl-desc {
  margin-top: 4px;
  font-size: 13px;
  color: #606266;
}
</style>
