<template>
  <div>
    <el-row :gutter="20">
      <!-- 左侧数据卡片 -->
      <el-col :span="8">
        <el-card shadow="hover" style="margin-bottom: 20px;">
          <div style="text-align: center;">
            <h3>学生总数</h3>
            <h1 style="color: #409EFF; font-size: 40px;">{{ totalStudents }}</h1>
          </div>
        </el-card>
        <el-card shadow="hover">
          <div style="text-align: center;">
            <h3>已落实就业</h3>
            <h1 style="color: #67C23A; font-size: 40px;">{{ employedCount }}</h1>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧图表 -->
      <el-col :span="16">
        <el-card shadow="hover">
          <h3>实习状态分布</h3>
          <!-- 图表容器 -->
          <div ref="chartRef" style="width: 100%; height: 400px;"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import axios from 'axios'

const totalStudents = ref(0)
const employedCount = ref(0)
const chartRef = ref(null)
let myChart = null

onMounted(async () => {
  // 1. 获取真实数据（这里模拟一下，你可以改成请求后端的统计接口）
  const res = await axios.get('http://localhost:8080/student/page?pageNum=1&pageSize=1000')
  if(res.data.code === 200) {
    totalStudents.value = res.data.data.total
  }

  // 2. 渲染图表
  myChart = echarts.init(chartRef.value)
  myChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { top: '5%', left: 'center' },
    series: [
      {
        name: '实习状态',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: { borderRadius: 10, borderColor: '#fff', borderWidth: 2 },
        data: [
          { value: 2, name: '已通过', itemStyle: { color: '#67C23A' } },
          { value: 1, name: '待审核', itemStyle: { color: '#E6A23C' } },
          { value: 1, name: '已驳回', itemStyle: { color: '#F56C6C' } }
        ]
      }
    ]
  })
})

// 窗口缩放时自适应
const resizeHandler = () => { myChart && myChart.resize() }
onMounted(() => window.addEventListener('resize', resizeHandler))
onUnmounted(() => window.removeEventListener('resize', resizeHandler))
</script>