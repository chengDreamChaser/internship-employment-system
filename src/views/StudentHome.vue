<template>
  <div>
    <!-- 到期提醒 -->
    <el-alert
      v-if="myExpiring.length > 0"
      type="warning"
      :closable="false"
      show-icon
      style="margin-bottom: 16px;"
    >
      <template #title>你的实习即将到期</template>
      <div v-for="e in myExpiring" :key="e.id" class="expiring-line">
        「{{ e.companyName }} · {{ e.position }}」将于 {{ e.endDate }} 结束，还剩 {{ e.daysLeft }} 天
        <el-button v-if="!e.summarySubmitted" type="warning" size="small" link @click="openSummaryDialog(e.id)">
          立即提交实习总结
        </el-button>
      </div>
    </el-alert>

    <!-- 概览卡片 -->
    <el-row :gutter="16" style="margin-bottom: 16px;">
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover" class="mini-card">
          <div class="mini-label">实习申请</div>
          <div class="mini-value">{{ summary.internCount || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover" class="mini-card">
          <div class="mini-label">实习通过</div>
          <div class="mini-value success">{{ summary.internPass || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover" class="mini-card">
          <div class="mini-label">就业登记</div>
          <div class="mini-value">{{ summary.employCount || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="hover" class="mini-card">
          <div class="mini-label">待审核</div>
          <div class="mini-value warning">{{ summary.pending || 0 }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-tabs v-model="activeTab" type="border-card">
      <el-tab-pane label="我的实习" name="internship">
        <el-button type="primary" @click="openInternDialog" style="margin-bottom: 20px;">提交新实习</el-button>
        <el-table :data="internshipList" border>
          <el-table-column prop="companyName" label="实习企业" />
          <el-table-column prop="position" label="实习岗位" />
          <el-table-column prop="startDate" label="开始日期" width="110" />
          <el-table-column prop="endDate" label="结束日期" width="110" />
          <el-table-column label="审核状态" width="140">
            <template #default="scope">
              <el-tag :type="scope.row.status === 0 ? 'warning' : (scope.row.status === 1 ? 'success' : 'danger')">
                {{ statusLabel(scope.row.status) }}
              </el-tag>
              <div v-if="scope.row.rejectReason" class="reject-reason">驳回原因：{{ scope.row.rejectReason }}</div>
            </template>
          </el-table-column>
          <el-table-column label="总结 / 成绩" width="160">
            <template #default="scope">
              <el-tag v-if="scope.row.summary" type="success" size="small">已提交总结</el-tag>
              <el-tag v-else type="info" size="small">未提交总结</el-tag>
              <div v-if="scope.row.score" class="score-text">{{ scope.row.score }} 分（{{ scope.row.scoreLevel }}）</div>
            </template>
          </el-table-column>

          <el-table-column label="附件" width="120">
            <template #default="scope">
              <el-button
                v-if="scope.row.attachment"
                type="primary"
                link
                size="small"
                @click="downloadFile(scope.row.attachment)"
              >查看材料</el-button>
              <span v-else class="no-file">无</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="240" fixed="right">
            <template #default="scope">
              <el-button
                v-if="scope.row.status === 0"
                type="danger"
                size="small"
                @click="withdrawInternship(scope.row.id)"
              >撤回</el-button>
              <el-button
                v-if="scope.row.status === 1 && !scope.row.summary"
                type="primary"
                size="small"
                @click="openSummaryDialog(scope.row.id)"
              >提交总结</el-button>
              <el-button type="primary" size="small" link @click="openTimeline(scope.row.id)">进度</el-button>
              <el-button
                v-if="scope.row.status === 1"
                type="success"
                size="small"
                link
                @click="downloadCertificate(scope.row.id)"
              >实习证明</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="我的就业" name="employment">
        <el-button type="success" @click="openEmployDialog" style="margin-bottom: 20px;">登记就业信息</el-button>
        <el-table :data="employmentList" border>
          <el-table-column prop="companyName" label="就业企业" />
          <el-table-column prop="position" label="就业岗位" />
          <el-table-column prop="salary" label="薪资" width="110" />
          <el-table-column prop="signDate" label="签约日期" width="120" />
          <el-table-column label="审核状态" width="140">
            <template #default="scope">
              <el-tag :type="scope.row.status === 0 ? 'warning' : (scope.row.status === 1 ? 'success' : 'danger')">
                {{ statusLabel(scope.row.status) }}
              </el-tag>
              <div v-if="scope.row.rejectReason" class="reject-reason">驳回原因：{{ scope.row.rejectReason }}</div>
            </template>
          </el-table-column>

          <el-table-column label="附件" width="120">
            <template #default="scope">
              <el-button
                v-if="scope.row.attachment"
                type="primary"
                link
                size="small"
                @click="downloadFile(scope.row.attachment)"
              >查看协议</el-button>
              <span v-else class="no-file">无</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="120" fixed="right">
            <template #default="scope">
              <el-button
                v-if="scope.row.status === 0"
                type="danger"
                size="small"
                @click="withdrawEmployment(scope.row.id)"
              >撤回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 提交实习弹窗 -->
    <el-dialog v-model="internDialog" title="提交实习记录" width="500px" @closed="formRef?.clearValidate()">
      <el-form ref="formRef" :model="internForm" :rules="rules" label-width="80px">
        <el-form-item label="实习企业" prop="companyName">
          <el-select
            v-model="internForm.companyName"
            placeholder="请选择或直接输入企业名称"
            filterable
            allow-create
            default-first-option
            style="width: 100%;"
          >
            <el-option v-for="item in companyList" :key="item.id" :label="item.companyName" :value="item.companyName" />
          </el-select>
        </el-form-item>
        <el-form-item label="工作城市" prop="city">
          <AreaSelect
            v-model="internForm.city"
            tip="选择到市即可，填写后你的实习会显示在就业去向地图上"
          />
        </el-form-item>
        <el-form-item label="实习岗位" prop="position">
          <el-input v-model="internForm.position" placeholder="如：Java开发" />
        </el-form-item>
        <el-form-item label="开始日期" prop="startDate">
          <el-date-picker v-model="internForm.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="结束日期" prop="endDate">
          <el-date-picker v-model="internForm.endDate" type="date" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="证明材料">
          <FileUpload
            v-model="internForm.attachment"
            v-model:fileName="internForm.attachmentName"
            biz="internship"
            tip="可上传实习协议、录用通知等（可选）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="internDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitInternship">提交</el-button>
      </template>
    </el-dialog>

    <!-- 登记就业弹窗 -->
    <el-dialog v-model="employDialog" title="登记就业信息" width="500px" @closed="employFormRef?.clearValidate()">
      <el-form ref="employFormRef" :model="employForm" :rules="employRules" label-width="80px">
        <el-form-item label="就业企业" prop="companyName">
          <el-select
            v-model="employForm.companyName"
            placeholder="请选择或直接输入企业名称"
            filterable
            allow-create
            default-first-option
            style="width: 100%;"
          >
            <el-option v-for="item in companyList" :key="item.id" :label="item.companyName" :value="item.companyName" />
          </el-select>
        </el-form-item>
        <el-form-item label="就业岗位" prop="position">
          <el-input v-model="employForm.position" placeholder="如：Java开发" />
        </el-form-item>
        <el-form-item label="工作城市" prop="city">
          <AreaSelect
            v-model="employForm.city"
            tip="选择到市即可，填写后你的就业去向会显示在地图上"
          />
        </el-form-item>
        <el-form-item label="薪资">
          <el-input v-model="employForm.salary" placeholder="如：10k-15k" />
        </el-form-item>
        <el-form-item label="签约日期">
          <el-date-picker v-model="employForm.signDate" type="date" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="就业协议">
          <FileUpload
            v-model="employForm.attachment"
            v-model:fileName="employForm.attachmentName"
            biz="employment"
            tip="可上传三方协议、劳动合同（可选）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="employDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitEmployment">提交</el-button>
      </template>
    </el-dialog>

    <!-- 提交实习总结 -->
    <el-dialog v-model="summaryDialog" title="提交实习总结" width="560px">
      <el-form label-width="80px">
        <el-form-item label="实习总结" required>
          <el-input
            v-model="summaryForm.summary"
            type="textarea"
            :rows="8"
            maxlength="2000"
            show-word-limit
            placeholder="请描述实习岗位职责、主要工作内容、遇到的问题与解决办法、收获与体会（至少 50 字）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="summaryDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitSummary">提交</el-button>
      </template>
    </el-dialog>

    <!-- 时间线 -->
    <el-dialog v-model="timelineVisible" title="实习进度" width="520px">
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
import { ref, onMounted, reactive } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import FileUpload from '../components/FileUpload.vue'
import AreaSelect from '../components/AreaSelect.vue'

const activeTab = ref('internship')
const studentNo = localStorage.getItem('userNo') || ''

const companyList = ref([])
const internshipList = ref([])
const employmentList = ref([])
const myExpiring = ref([])
const summary = ref({})
const submitting = ref(false)
const formRef = ref(null)

const internDialog = ref(false)
const internForm = reactive({ studentNo, companyName: '', position: '', city: '', startDate: '', endDate: '', attachment: '', attachmentName: '' })

const employDialog = ref(false)
const employFormRef = ref(null)
const employForm = reactive({ studentNo, companyName: '', position: '', city: '', salary: '', signDate: '', attachment: '', attachmentName: '' })

const summaryDialog = ref(false)
const summaryForm = reactive({ id: null, summary: '' })

const timelineVisible = ref(false)
const timeline = ref([])

const statusLabel = (s) => (s === 0 ? '待审核' : s === 1 ? '已通过' : s === 2 ? '已驳回' : '-')
const formatTime = (t) => (t ? String(t).replace('T', ' ').substring(0, 19) : '')

const rules = {
  companyName: [{ required: true, message: '请选择或输入实习企业', trigger: 'change' }],
  position: [{ required: true, message: '请输入实习岗位', trigger: 'blur' }],
  city: [{ required: true, message: '请选择工作城市', trigger: 'change' }],
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  endDate: [
    { required: true, message: '请选择结束日期', trigger: 'change' },
    {
      validator: (rule, value, cb) => {
        if (value && internForm.startDate && value < internForm.startDate) {
          return cb(new Error('结束日期不能早于开始日期'))
        }
        cb()
      },
      trigger: 'change'
    }
  ]
}

const employRules = {
  companyName: [{ required: true, message: '请选择或输入就业企业', trigger: 'change' }],
  position: [{ required: true, message: '请输入就业岗位', trigger: 'blur' }],
  city: [{ required: true, message: '请选择工作城市', trigger: 'change' }]
}

const loadCompanies = async () => {
  const res = await axios.get('/api/company/list')
  if (res.data.code === 200) companyList.value = res.data.data
}

const loadCities = async () => {
  try {
    const res = await axios.get('/api/options/cities')
    if (res.data.code === 200) cityOptions.value = res.data.data
  } catch (e) {}
}

const loadInternships = async () => {
  const res = await axios.get('/api/internship/page', {
    params: { pageNum: 1, pageSize: 100, studentNo }
  })
  if (res.data.code === 200) internshipList.value = res.data.data.records
}

const loadEmployments = async () => {
  const res = await axios.get('/api/employment/page', {
    params: { pageNum: 1, pageSize: 100, studentNo }
  })
  if (res.data.code === 200) employmentList.value = res.data.data.records
}

const loadSummary = async () => {
  try {
    const res = await axios.get('/api/portal/summary', { params: { studentNo } })
    if (res.data.code === 200) summary.value = res.data.data
  } catch (e) {}
}

const loadExpiring = async () => {
  try {
    const res = await axios.get('/api/internship/expiring', { params: { days: 15 } })
    if (res.data.code === 200) {
      myExpiring.value = res.data.data.filter((e) => e.studentNo === studentNo)
    }
  } catch (e) {}
}

const submitInternship = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const res = await axios.post('/api/internship/submit', internForm)
    if (res.data.code === 200) {
      ElMessage.success('提交成功，等待审核')
      internDialog.value = false
      loadInternships()
      loadSummary()
    } else {
      ElMessage.error(res.data.msg || '提交失败')
    }
  } finally {
    submitting.value = false
  }
}

const submitEmployment = async () => {
  if (employFormRef.value) {
    const valid = await employFormRef.value.validate().catch(() => false)
    if (!valid) return
  }
  submitting.value = true
  try {
    const res = await axios.post('/api/employment/submit', employForm)
    if (res.data.code === 200) {
      ElMessage.success('登记成功，等待审核')
      employDialog.value = false
      loadEmployments()
      loadSummary()
    } else {
      ElMessage.error(res.data.msg || '提交失败')
    }
  } finally {
    submitting.value = false
  }
}

const withdrawInternship = async (id) => {
  try {
    await ElMessageBox.confirm('确定要撤回这条实习申请吗？撤回后可重新提交。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const res = await axios.delete(`/api/internship/withdraw/${id}`)
  if (res.data.code === 200) {
    ElMessage.success('撤回成功')
    loadInternships()
    loadSummary()
  } else {
    ElMessage.error(res.data.msg || '撤回失败')
  }
}

const withdrawEmployment = async (id) => {
  try {
    await ElMessageBox.confirm('确定要撤回这条就业登记吗？撤回后可重新提交。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const res = await axios.delete(`/api/employment/withdraw/${id}`)
  if (res.data.code === 200) {
    ElMessage.success('撤回成功')
    loadEmployments()
    loadSummary()
  } else {
    ElMessage.error(res.data.msg || '撤回失败')
  }
}

const openInternDialog = () => {
  Object.assign(internForm, { companyName: '', position: '', city: '', startDate: '', endDate: '', attachment: '', attachmentName: '' })
  internDialog.value = true
}

const openEmployDialog = () => {
  Object.assign(employForm, { companyName: '', position: '', city: '', salary: '', signDate: '', attachment: '', attachmentName: '' })
  employDialog.value = true
}

const openSummaryDialog = (id) => {
  summaryForm.id = id
  summaryForm.summary = ''
  summaryDialog.value = true
}

const submitSummary = async () => {
  if (!summaryForm.summary || summaryForm.summary.length < 50) {
    return ElMessage.warning('实习总结至少 50 字')
  }
  submitting.value = true
  try {
    const res = await axios.put(`/api/internship/summary/${summaryForm.id}`, { summary: summaryForm.summary })
    if (res.data.code === 200) {
      ElMessage.success('实习总结提交成功')
      summaryDialog.value = false
      loadInternships()
      loadExpiring()
    } else {
      ElMessage.error(res.data.msg || '提交失败')
    }
  } finally {
    submitting.value = false
  }
}

const openTimeline = async (id) => {
  const res = await axios.get(`/api/internship/timeline/${id}`)
  if (res.data.code === 200) {
    timeline.value = res.data.data
    timelineVisible.value = true
  }
}

const downloadFile = (path) => {
  if (!path) return
  openWithToken('/api/file/download?path=' + encodeURIComponent(path))
}

const downloadCertificate = (id) => {
  openWithToken(`/api/certificate/internship/${id}`)
}

onMounted(() => {
  loadCompanies()
  loadCities()
  loadInternships()
  loadEmployments()
  loadSummary()
  loadExpiring()
})
</script>

<style scoped>
.expiring-line {
  margin-top: 4px;
  font-size: 13px;
}
.mini-card {
  text-align: center;
  margin-bottom: 8px;
}
.mini-label {
  font-size: 13px;
  color: #909399;
}
.mini-value {
  margin-top: 4px;
  font-size: 24px;
  font-weight: 700;
  color: #409eff;
}
.mini-value.success {
  color: #67c23a;
}
.mini-value.warning {
  color: #e6a23c;
}
.reject-reason {
  margin-top: 2px;
  font-size: 11px;
  color: #f56c6c;
}
.score-text {
  margin-top: 2px;
  font-size: 12px;
  font-weight: 600;
  color: #e6a23c;
}
.no-file {
  font-size: 12px;
  color: #c0c4cc;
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
