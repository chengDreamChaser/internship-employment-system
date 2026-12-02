<template>
  <div class="area-select">
    <!-- 级联选择器 -->
    <el-cascader
      v-model="selected"
      :options="districtMode ? areaOptions : cityOptions"
      :props="cascaderProps"
      :placeholder="placeholder"
      filterable
      clearable
      :show-all-levels="false"
      :teleported="true"
      popper-class="area-select-popper"
      :popper-options="popperOptions"
      :style="{ width: '100%' }"
      @change="onChange"
    />

    <!-- 已选内容展示 -->
    <div v-if="text" class="selected-text">
      <el-icon><LocationInformation /></el-icon>
      <span>{{ fullText }}</span>
      <el-button type="danger" link size="small" @click="clear">清除</el-button>
    </div>

    <div v-if="tip" class="area-tip">{{ tip }}</div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { LocationInformation } from '@element-plus/icons-vue'
import areaData from '../assets/china-area.json'

const props = defineProps({
  /** 绑定值：存到数据库的城市名，如 "武汉" */
  modelValue: { type: String, default: '' },
  /** 是否展示到区县（三级）；false 只到市（二级） */
  districtMode: { type: Boolean, default: false },
  /** 占位文字 */
  placeholder: { type: String, default: '请选择省份 / 城市' },
  /** 提示文字 */
  tip: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue', 'update:fullText'])

// 下拉面板定位：限制高度，空间不足时自动向上弹，避免超出可视区被截断
const popperOptions = {
  placement: 'bottom-start',
  modifiers: [
    // 空间不足时优先向上弹出，并限制在父容器内，避免被弹窗遮挡
    { name: 'flip', options: { fallbackPlacements: ['bottom', 'top'], padding: { top: 60, bottom: 60 } } },
    { name: 'preventOverflow', options: { padding: 12, altAxis: true } },
    { name: 'offset', options: { offset: [0, 6] } }
  ],
  strategy: 'fixed'
}

const selected = ref([])
const text = ref('')

// 选项：省 → 市（去掉"市"字后缀作为存储值）
// 注意：台湾省 / 香港 / 澳门没有下级，checkStrictly=false 时它们会成为"不可选"的父节点，
// 所以给它们补一个与自身同名的叶子节点，保证可以选中并让面板收起。
const cityOptions = computed(() =>
  areaData.map((p) => {
    const rawChildren = p.children || []
    const children = rawChildren.length
      ? rawChildren.map((c) => ({
          value: c.name,
          label: c.name,
          ...(props.districtMode && c.children && c.children.length
            ? { children: c.children.map((g) => ({ value: g.name, label: g.name })) }
            : {})
        }))
      : [{ value: p.name, label: p.name }] // 港澳台：补一个同名子节点，可直接选中

    return {
      value: p.name,
      label: p.name,
      children
    }
  })
)

const areaOptions = cityOptions

// 用 reactive 保证 props 能被 Element Plus 正确读取并响应
const cascaderProps = reactive({
  // 鼠标悬停即展开下一级，点击叶子节点完成选择（Element Plus 会自动收起面板）
  expandTrigger: 'hover',
  // false = 必须选到最后一级才算选中；这样点「武汉市」后面板才会自动关闭
  checkStrictly: false,
  emitPath: true
})

// 完整文本：湖北省 / 武汉市 / 武昌区
const fullText = computed(() => selected.value.join(' / '))

// 存储值：取最后一级（城市或区县），并去掉常见后缀
const cleanName = (name) => {
  if (!name) return ''
  return name
    .replace(/(特别行政区|维吾尔自治区|壮族自治区|回族自治区|自治区|自治州|地区|省|市)$/, '')
    || name
}

const onChange = (val) => {
  if (!val || val.length === 0) {
    text.value = ''
    emit('update:modelValue', '')
    emit('update:fullText', '')
    return
  }
  const last = val[val.length - 1]
  text.value = val.join(' ')
  emit('update:modelValue', cleanName(last))
  emit('update:fullText', val.join(' / '))
}

const clear = () => {
  selected.value = []
  text.value = ''
  emit('update:modelValue', '')
  emit('update:fullText', '')
}

// 外部回填：把 "武汉" 这类已存值反查成完整路径
const findPath = (target) => {
  if (!target) return []
  const t = cleanName(target)
  const MUNICIPALITIES = ['北京市', '天津市', '上海市', '重庆市']

  for (const p of areaData) {
    const provinceName = p.name
    const provinceClean = cleanName(provinceName)
    const kids = p.children || []

    // ① 目标就是省级本身
    if (provinceClean === t || provinceName === target) {
      if (!kids.length) return [provinceName, provinceName] // 港澳台：同名叶子
      // 直辖市 / 只记得省名：取第一个下级作为终点
      return [provinceName, kids[0].name]
    }

    // ② 匹配省下的城市
    for (const c of kids) {
      if (cleanName(c.name) === t || c.name === target) {
        return [provinceName, c.name]
      }
      // ③ 匹配区县
      for (const g of c.children || []) {
        if (cleanName(g.name) === t || g.name === target) {
          return [provinceName, c.name, g.name]
        }
      }
    }
  }
  return []
}

watch(
  () => props.modelValue,
  (val) => {
    if (!val) {
      if (selected.value.length) {
        selected.value = []
        text.value = ''
      }
      return
    }
    // 避免自己触发自己
    const current = selected.value.length ? cleanName(selected.value[selected.value.length - 1]) : ''
    if (current === cleanName(val)) return
    const path = findPath(val)
    if (path.length) {
      selected.value = path
      text.value = path.join(' ')
    } else {
      // 找不到就显示原文（兼容"纽约"这类境外城市）
      selected.value = []
      text.value = val
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.area-select {
  width: 100%;
}
:deep(.el-cascader) {
  width: 100%;
}

/* 级联下拉面板：不透明背景 + 限制高度，避免被弹窗截断或透出下层内容 */
:deep(.el-cascader__dropdown) {
  background: #ffffff !important;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  box-shadow: 0 6px 20px rgba(30, 60, 114, 0.16);
  z-index: 3000;
}
:deep(.el-cascader-menu) {
  background: #ffffff;
  max-height: 260px;
  overflow-y: auto;
}
:deep(.el-cascader-menu__wrap) {
  max-height: 260px;
}
:deep(.el-cascader-node) {
  background: #ffffff;
}
:deep(.el-cascader-node.is-hovering),
:deep(.el-cascader-node:hover) {
  background: #f5f9ff;
}

.selected-text {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 6px;
  padding: 5px 10px;
  font-size: 13px;
  color: #409eff;
  background: #ecf5ff;
  border-radius: 6px;
}
.area-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}
</style>

<!-- 级联面板挂载到 body，需要全局样式 -->
<style>
.area-select-popper {
  z-index: 3000 !important;
}
/* 面板整体高度 */
.area-select-popper .el-cascader-panel {
  max-height: 300px;
  height: 300px;
  overflow: hidden;
}
/* 每一列：固定高度 + 内部滚动，保证 34 个省能在框内滚动查看 */
.area-select-popper .el-cascader-menu {
  background: #ffffff;
  min-width: 160px;
  height: 100%;
  max-height: 300px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
.area-select-popper .el-cascader-menu__wrap {
  height: 100% !important;
  max-height: 300px !important;
  overflow-y: auto !important;
  overflow-x: hidden;
}
.area-select-popper .el-cascader-menu__list {
  max-height: none;
  overflow: visible;
  padding: 6px 0;
}
.area-select-popper .el-cascader-node {
  background: #ffffff;
  min-height: 34px;
}
.area-select-popper .el-cascader-node.is-hovering {
  background: #f5f9ff;
}
.area-select-popper .el-cascader-node.in-active-path,
.area-select-popper .el-cascader-node.is-active {
  color: #409eff;
  font-weight: 600;
}
</style>