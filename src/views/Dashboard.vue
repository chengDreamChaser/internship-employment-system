<template>
  <div v-loading="loading">
    <!-- 指标卡片 -->
    <el-row :gutter="16" class="stat-row">
      <el-col :xs="12" :sm="12" :md="6" v-for="card in cards" :key="card.key">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-inner">
            <div class="stat-icon" :style="{ background: card.bg }">
              <el-icon :size="24"><component :is="card.icon" /></el-icon>
            </div>
            <div class="stat-text">
              <div class="stat-label">{{ card.label }}</div>
              <div class="stat-value" :style="{ color: card.color }">
                {{ overview[card.key] ?? 0 }}<span v-if="card.unit" class="stat-unit">{{ card.unit }}</span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover" class="chart-card">
          <template #header><span>实习审核状态分布</span></template>
          <div ref="internChartRef" style="width: 100%; height: 320px;"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover" class="chart-card">
          <template #header><span>就业审核状态分布</span></template>
          <div ref="employChartRef" style="width: 100%; height: 320px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover" class="chart-card">
          <template #header><span>各专业就业去向（已通过）</span></template>
          <div ref="majorChartRef" style="width: 100%; height: 320px;"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover" class="chart-card">
          <template #header><span>实习企业 TOP10</span></template>
          <div ref="companyChartRef" style="width: 100%; height: 320px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="hover" class="chart-card" style="margin-top: 16px;">
      <template #header><span>近 12 个月实习提交趋势</span></template>
      <div ref="trendChartRef" style="width: 100%; height: 300px;"></div>
    </el-card>

    <el-card shadow="hover" style="margin-top: 16px;">
      <template #header><span>按班级汇总</span></template>
      <el-table :data="classRows" border>
        <el-table-column prop="className" label="班级" />
        <el-table-column prop="studentCnt" label="学生人数" width="140" />
        <el-table-column prop="internPassCnt" label="实习通过" width="140" />
        <el-table-column prop="employPassCnt" label="就业通过" width="140" />
        <el-table-column label="班级落实率" width="180">
          <template #default="scope">
            <el-progress
              :percentage="rateOf(scope.row)"
              :color="rateColor(rateOf(scope.row))"
              :stroke-width="16"
            />
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, markRaw } from 'vue'
import axios from 'axios'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { UserFilled, Briefcase, TrendCharts, Clock } from '@element-plus/icons-vue'

const loading = ref(false)
const overview = ref({})
const classRows = ref([])

const cards = [
  { key: 'totalStudents', label: '学生总数', icon: markRaw(UserFilled), color: '#409EFF', bg: 'rgba(64,158,255,.12)', unit: ' 人' },
  { key: 'internPass', label: '实习已通过', icon: markRaw(Briefcase), color: '#67C23A', bg: 'rgba(103,194,58,.12)', unit: ' 条' },
  { key: 'employPass', label: '就业已落实', icon: markRaw(TrendCharts), color: '#E6A23C', bg: 'rgba(230,162,60,.12)', unit: ' 人' },
  { key: 'pending', label: '待审核记录', icon: markRaw(Clock), color: '#F56C6C', bg: 'rgba(245,108,108,.12)', unit: ' 条' }
]

const internChartRef = ref(null)
const employChartRef = ref(null)
const majorChartRef = ref(null)
const companyChartRef = ref(null)
const trendChartRef = ref(null)
const charts = []

const STATUS_COLORS = { 待审核: '#E6A23C', 已通过: '#67C23A', 已驳回: '#F56C6C' }

const rateOf = (row) => {
  const total = Number(row.studentCnt) || 0
  const pass = (Number(row.internPassCnt) || 0) + (Number(row.employPassCnt) || 0)
  if (!total) return 0
  const placed = Math.min(pass, total) // 防止同一学生重复计数导致超过 100
  return Math.round((placed / total) * 100)
}
const rateColor = (p) => (p >= 80 ? '#67C23A' : p >= 50 ? '#E6A23C' : '#F56C6C')

const pieOption = (title, data) => {
  // 只有一类数据时，补一个透明的“其余”让环形图看起来正常，并在标签里说明
  const isEmpty = !data || data.length === 0
  const single = data && data.length === 1
  const seriesData = isEmpty
    ? [{ name: '暂无数据', value: 1, itemStyle: { color: '#f0f2f5' } }]
    : single
      ? [
          ...data.map((d) => ({ ...d, itemStyle: { color: STATUS_COLORS[d.name] || '#409399' } })),
          { name: '其他状态（无）', value: 0.0001, itemStyle: { color: 'transparent' } }
        ]
      : data.map((d) => ({ ...d, itemStyle: { color: STATUS_COLORS[d.name] || '#909399' } }))

  return {
    tooltip: { trigger: 'item', formatter: isEmpty ? '暂无数据' : '{b}：{c} 条（{d}%）' },
    legend: { bottom: 0, icon: 'circle' },
    graphic: isEmpty || single
      ? {
          type: 'text',
          left: 'center',
          top: '42%',
          style: {
            text: isEmpty ? '暂无数据' : `${data[0].name}\n${data[0].value} 条`,
            textAlign: 'center',
            fill: isEmpty ? '#c0c4cc' : '#303133',
            fontSize: isEmpty ? 14 : 15,
            fontWeight: 600,
            lineHeight: 22
          }
        }
      : [],
    series: [
      {
        name: title,
        type: 'pie',
        radius: isEmpty || single ? ['52%', '68%'] : ['45%', '68%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
        label: { show: !isEmpty && !single, formatter: '{b}\n{c}' },
        labelLine: { show: !isEmpty && !single },
        data: seriesData
      }
    ]
  }
}

const barOption = (data, color, unit = '') => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 10, right: 20, top: 20, bottom: 10, containLabel: true },
  xAxis: { type: 'category', data: data.map((d) => d.name), axisLabel: { interval: 0, rotate: data.length > 6 ? 20 : 0 } },
  yAxis: { type: 'value', minInterval: 1 },
  series: [{
    type: 'bar',
    barMaxWidth: 36,
    itemStyle: { color, borderRadius: [6, 6, 0, 0] },
    label: { show: true, position: 'top', formatter: `{c}${unit}` },
    data: data.map((d) => Number(d.value) || 0)
  }]
})

const trendOption = (data) => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 10, right: 20, top: 30, bottom: 10, containLabel: true },
  xAxis: { type: 'category', boundaryGap: false, data: data.map((d) => d.name) },
  yAxis: { type: 'value', minInterval: 1 },
  series: [{
    type: 'line',
    smooth: true,
    symbolSize: 8,
    data: data.map((d) => Number(d.value) || 0),
    itemStyle: { color: '#409EFF' },
    areaStyle: {
      color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: 'rgba(64,158,255,.45)' },
        { offset: 1, color: 'rgba(64,158,255,.03)' }
      ])
    }
  }]
})

const renderAll = (chartsData) => {
  const opts = [
    [internChartRef, pieOption('实习状态', chartsData.internshipStatus || [])],
    [employChartRef, pieOption('就业状态', chartsData.employmentStatus || [])],
    [majorChartRef, barOption(chartsData.employByMajor || [], '#409EFF', ' 人')],
    [companyChartRef, barOption(chartsData.topInternCompanies || [], '#67C23A', ' 人次')],
    [trendChartRef, trendOption(chartsData.internshipTrend || [])]
  ]
  charts.length = 0
  opts.forEach(([refEl, option]) => {
    if (!refEl.value) return
    const c = echarts.init(refEl.value)
    c.setOption(option)
    charts.push(c)
  })
}

const loadData = async () => {
  loading.value = true
  try {
    const [ov, ch, cls] = await Promise.all([
      axios.get('/api/statistics/overview'),
      axios.get('/api/statistics/charts'),
      axios.get('/api/statistics/classes')
    ])
    if (ov.data.code === 200) overview.value = ov.data.data
    if (cls.data.code === 200) classRows.value = cls.data.data
    if (ch.data.code === 200) renderAll(ch.data.data)
  } catch (error) {
    ElMessage.error('加载统计数据失败')
  } finally {
    loading.value = false
  }
}

const resizeHandler = () => charts.forEach((c) => c.resize())

onMounted(() => {
  loadData()
  window.addEventListener('resize', resizeHandler)
})
onUnmounted(() => {
  window.removeEventListener('resize', resizeHandler)
  charts.forEach((c) => c.dispose())
})
</script>

<style scoped>
.stat-row { margin-bottom: 16px; }
.stat-card { border-radius: 12px; margin-bottom: 8px; }
.stat-inner { display: flex; align-items: center; gap: 14px; }
.stat-icon {
  width: 52px;
  height: 52px;
  flex-shrink: 0;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.stat-text {
  min-width: 0;
}
.stat-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 4px;
  white-space: nowrap;
}
.stat-value {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.1;
  white-space: nowrap;
}
.stat-unit { font-size: 13px; font-weight: normal; color: #909399; margin-left: 2px; }
.chart-card { border-radius: 12px; margin-bottom: 8px; }

@media (max-width: 768px) {
  .stat-inner { gap: 10px; }
  .stat-icon { width: 42px; height: 42px; }
  .stat-label { font-size: 12px; }
  .stat-value { font-size: 22px; }
}
</style>
