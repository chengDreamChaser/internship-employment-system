<template>
  <div>
    <el-card style="margin-bottom: 20px;">
      <div class="map-toolbar">
        <div>
          <el-radio-group v-model="type" @change="loadData">
            <el-radio-button value="employment">就业去向</el-radio-button>
            <el-radio-button value="internship">实习去向</el-radio-button>
          </el-radio-group>
        </div>
        <div class="stat-total">
          覆盖 <span class="num">{{ totalPeople }}</span> 人 · <span class="num">{{ list.length }}</span> 个地区
        </div>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="16">
        <el-card shadow="hover">
          <template #header><span>全国分布（按省份）</span></template>
          <div ref="mapRef" v-loading="loading" style="width: 100%; height: 560px;"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover" style="height: 100%;">
          <template #header><span>城市排行</span></template>
          <div ref="barRef" v-loading="loading" style="width: 100%; height: 560px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-alert
      v-if="missing.total > 0"
      type="warning"
      :closable="false"
      show-icon
      style="margin-top: 16px;"
    >
      <template #title>
        有 {{ missing.total }} 条已通过的记录还没有工作城市，无法显示在地图上
      </template>
      <div class="missing-list">
        <el-tag
          v-for="(m, i) in missingItems"
          :key="i"
          type="warning"
          size="small"
          effect="plain"
        >
          {{ m.type }} · {{ m.name }}（{{ m.studentNo }}）· {{ m.companyName }}
        </el-tag>
      </div>
      <div class="missing-tip">
        可在「实习管理 / 就业管理」中找到对应记录，或让学生重新提交时填写城市。
      </div>
    </el-alert>

    <el-alert
      v-if="list.length === 0 && !loading"
      type="info"
      :closable="false"
      show-icon
      style="margin-top: 16px;"
      title="暂无数据"
      description="只有审核通过的记录才会出现在地图上，且需要填写工作城市。"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import axios from 'axios'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'

const type = ref('employment')
const list = ref([])
const totalPeople = ref(0)
const loading = ref(false)
const missing = ref({ total: 0, internship: [], employment: [] })
const missingItems = computed(() => [...(missing.value.internship || []), ...(missing.value.employment || [])].slice(0, 20))
const mapRef = ref(null)
const barRef = ref(null)
let mapChart = null
let barChart = null
let mapRegistered = false

// 城市 → 省份（用于把城市级数据聚合到省级地图上）
const CITY_TO_PROVINCE = {
  北京: '北京市', 上海: '上海市', 天津: '天津市', 重庆: '重庆市',
  广州: '广东省', 深圳: '广东省', 珠海: '广东省', 东莞: '广东省', 佛山: '广东省',
  杭州: '浙江省', 宁波: '浙江省', 温州: '浙江省', 嘉兴: '浙江省',
  南京: '江苏省', 苏州: '江苏省', 无锡: '江苏省', 常州: '江苏省', 南通: '江苏省',
  武汉: '湖北省', 宜昌: '湖北省', 襄阳: '湖北省',
  成都: '四川省', 绵阳: '四川省',
  西安: '陕西省', 长沙: '湖南省', 郑州: '河南省', 合肥: '安徽省',
  济南: '山东省', 青岛: '山东省', 烟台: '山东省', 潍坊: '山东省',
  福州: '福建省', 厦门: '福建省', 泉州: '福建省',
  南昌: '江西省', 石家庄: '河北省', 保定: '河北省', 唐山: '河北省',
  太原: '山西省', 沈阳: '辽宁省', 大连: '辽宁省', 长春: '吉林省', 哈尔滨: '黑龙江省',
  南宁: '广西壮族自治区', 昆明: '云南省', 贵阳: '贵州省', 兰州: '甘肃省',
  乌鲁木齐: '新疆维吾尔自治区', 呼和浩特: '内蒙古自治区', 银川: '宁夏回族自治区',
  西宁: '青海省', 拉萨: '西藏自治区', 海口: '海南省', 三亚: '海南省'
}

const PROVINCE_NAMES = [
  '北京市', '天津市', '河北省', '山西省', '内蒙古自治区', '辽宁省', '吉林省', '黑龙江省',
  '上海市', '江苏省', '浙江省', '安徽省', '福建省', '江西省', '山东省', '河南省',
  '湖北省', '湖南省', '广东省', '广西壮族自治区', '海南省', '重庆市', '四川省', '贵州省',
  '云南省', '西藏自治区', '陕西省', '甘肃省', '青海省', '宁夏回族自治区', '新疆维吾尔自治区',
  '台湾省', '香港特别行政区', '澳门特别行政区'
]

const normalizeProvince = (name) => {
  if (!name) return null
  const n = String(name).replace(/(市|省|自治区|特别行政区|壮族|回族|维吾尔)/g, '')
  const hit = PROVINCE_NAMES.find((p) =>
    p.replace(/(市|省|自治区|特别行政区|壮族|回族|维吾尔)/g, '') === n
  )
  return hit || null
}

const loadMap = async () => {
  if (mapRegistered) return true
  try {
    const res = await axios.get('/china.json')
    echarts.registerMap('china', res.data)
    mapRegistered = true
    return true
  } catch (e) {
    return false
  }
}

const render = () => {
  const cityData = list.value.filter((d) => d.name !== '其他')

  // 聚合到省级
  const provinceMap = {}
  list.value.forEach((d) => {
    const province = CITY_TO_PROVINCE[d.name] || normalizeProvince(d.name)
    if (province) {
      provinceMap[province] = (provinceMap[province] || 0) + Number(d.value)
    }
  })
  const provinceData = Object.entries(provinceMap).map(([name, value]) => ({ name, value }))
  const maxValue = Math.max(1, ...provinceData.map((d) => d.value))

  if (mapChart && mapRegistered) {
    mapChart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: (p) => `${p.name}<br/>人数：${p.value || 0}`
      },
      visualMap: {
        min: 0,
        max: maxValue,
        left: 'left',
        bottom: '5%',
        text: ['多', '少'],
        calculable: true,
        inRange: { color: ['#e6f1ff', '#409eff', '#1e3c72'] }
      },
      series: [
        {
          name: '人数',
          type: 'map',
          map: 'china',
          roam: true,
          zoom: 1.15,
          label: { show: false },
          emphasis: {
            label: { show: true, color: '#fff' },
            itemStyle: { areaColor: '#f59e0b' }
          },
          itemStyle: { borderColor: '#93c5fd', borderWidth: 0.6 },
          data: provinceData
        }
      ]
    }, true)
  }

  if (barChart) {
    const sorted = [...cityData].sort((a, b) => b.value - a.value).slice(0, 12)
    barChart.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 10, right: 30, top: 20, bottom: 10, containLabel: true },
      xAxis: { type: 'value', minInterval: 1 },
      yAxis: {
        type: 'category',
        data: sorted.map((d) => d.name).reverse(),
        axisLabel: { fontSize: 12 }
      },
      series: [
        {
          type: 'bar',
          barMaxWidth: 22,
          data: sorted.map((d) => Number(d.value)).reverse(),
          itemStyle: {
            borderRadius: [0, 6, 6, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
              { offset: 0, color: '#409eff' },
              { offset: 1, color: '#6366f1' }
            ])
          },
          label: { show: true, position: 'right' }
        }
      ]
    }, true)
  }
}

const loadData = async () => {
  loading.value = true
  try {
    const url = type.value === 'employment' ? '/api/map/employment' : '/api/map/internship'
    const res = await axios.get(url)
    if (res.data.code === 200) {
      list.value = res.data.data || []
      totalPeople.value = list.value.reduce((s, d) => s + Number(d.value), 0)
      await loadMap()
      render()
    } else {
      ElMessage.error(res.data.msg || '加载失败')
    }
    const missRes = await axios.get('/api/map/missing')
    if (missRes.data.code === 200) missing.value = missRes.data.data
  } catch (e) {
    ElMessage.error('加载地图数据失败')
  } finally {
    loading.value = false
  }
}

const resizeHandler = () => {
  mapChart && mapChart.resize()
  barChart && barChart.resize()
}

onMounted(async () => {
  if (mapRef.value) mapChart = echarts.init(mapRef.value)
  if (barRef.value) barChart = echarts.init(barRef.value)
  await loadMap()
  await loadData()
  window.addEventListener('resize', resizeHandler)
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeHandler)
  mapChart && mapChart.dispose()
  barChart && barChart.dispose()
})
</script>

<style scoped>
.map-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-total {
  font-size: 14px;
  color: #606266;
}
.missing-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
  max-height: 120px;
  overflow-y: auto;
}
.missing-tip {
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
}
.stat-total .num {
  font-size: 20px;
  font-weight: 700;
  color: #409eff;
  margin: 0 2px;
}
</style>
