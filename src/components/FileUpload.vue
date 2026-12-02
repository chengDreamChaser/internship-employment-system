<template>
  <div class="file-upload">
    <!-- 已上传 -->
    <div v-if="modelValue" class="uploaded">
      <el-icon class="file-icon"><Document /></el-icon>
      <span class="file-name" :title="displayName">{{ displayName }}</span>
      <span class="file-size">{{ fileSize }}</span>
      <el-button type="primary" link size="small" @click="preview">预览</el-button>
      <el-button type="danger" link size="small" @click="remove">删除</el-button>
    </div>

    <!-- 上传按钮 -->
    <div v-else class="upload-area">
      <el-upload
        ref="uploadRef"
        :auto-upload="false"
        :show-file-list="false"
        :before-upload="beforeUpload"
        :on-change="onChange"
        :accept="accept"
        drag
        class="uploader"
      >
        <el-icon class="upload-icon" :size="28"><UploadFilled /></el-icon>
        <div class="upload-text">
          将文件拖到此处，或<em>点击选择</em>
        </div>
        <div class="upload-hint">{{ sizeHint }}</div>
      </el-upload>
      <div v-if="tip" class="upload-tip">{{ tip }}</div>
    </div>

    <div v-if="uploading" class="upload-progress">
      <el-progress :percentage="100" :indeterminate="true" :duration="1.2" />
      <span>上传中...</span>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { UploadFilled, Document } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: { type: String, default: '' },   // 相对路径
  fileName: { type: String, default: '' },     // 原始文件名
  biz: { type: String, default: 'other' },     // 业务类型
  tip: { type: String, default: '' },
  maxSizeMb: { type: Number, default: 10 }
})

const emit = defineEmits(['update:modelValue', 'update:fileName'])

const uploadRef = ref(null)
const uploading = ref(false)
const localSize = ref('')

const ACCEPT_EXT = ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'jpg', 'jpeg', 'png', 'zip', 'rar']
const accept = computed(() => ACCEPT_EXT.map((e) => '.' + e).join(','))
const sizeHint = computed(() => `支持 PDF/Word/Excel/图片/压缩包，单个不超过 ${props.maxSizeMb}MB`)

const displayName = computed(() => props.fileName || '已上传文件')
const fileSize = computed(() => localSize.value)

// 上传前校验（el-upload 的 before-upload 在 auto-upload=false 时不触发，所以用 on-change）
const validate = (file) => {
  const name = file.name || ''
  const ext = name.split('.').pop().toLowerCase()
  if (!ACCEPT_EXT.includes(ext)) {
    ElMessage.error(`不支持的文件类型（.${ext}），仅支持 ${ACCEPT_EXT.join('、')}`)
    return false
  }
  if (file.size > props.maxSizeMb * 1024 * 1024) {
    const mb = (file.size / 1024 / 1024).toFixed(1)
    ElMessage.error(`文件 ${mb}MB 超过限制（${props.maxSizeMb}MB），请压缩后上传`)
    return false
  }
  if (file.size === 0) {
    ElMessage.error('不能上传空文件')
    return false
  }
  return true
}

const formatSize = (bytes) => {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

const onChange = async (uploadFile) => {
  const raw = uploadFile.raw
  if (!raw) return
  if (!validate(raw)) {
    uploadRef.value?.clearFiles()
    return
  }
  uploading.value = true
  try {
    const form = new FormData()
    form.append('file', raw)
    form.append('biz', props.biz)
    const res = await axios.post('/api/file/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data.code === 200) {
      emit('update:modelValue', res.data.data.path)
      emit('update:fileName', res.data.data.name)
      localSize.value = res.data.data.sizeText
      ElMessage.success('上传成功')
    } else {
      ElMessage.error(res.data.msg || '上传失败')
    }
  } catch (e) {
    const msg = e?.response?.data?.msg || '上传失败，请检查网络或文件大小'
    ElMessage.error(msg)
  } finally {
    uploading.value = false
    uploadRef.value?.clearFiles()
  }
}

const beforeUpload = () => false // 不使用组件自带的上传逻辑

const preview = () => {
  if (!props.modelValue) return
  const url = '/api/file/download?path=' + encodeURIComponent(props.modelValue)
  window.open(url, '_blank')
}

const remove = () => {
  emit('update:modelValue', '')
  emit('update:fileName', '')
  localSize.value = ''
}
</script>

<style scoped>
.file-upload {
  width: 100%;
}
.uploader {
  width: 100%;
}
:deep(.el-upload) {
  width: 100%;
}
:deep(.el-upload-dragger) {
  width: 100%;
  padding: 18px 12px;
  border-radius: 10px;
  border: 1px dashed #c0c4cc;
  background: #fafbfc;
  transition: all 0.25s;
}
:deep(.el-upload-dragger:hover) {
  border-color: #409eff;
  background: #f0f7ff;
}
.upload-icon {
  color: #909399;
  margin-bottom: 6px;
}
.upload-text {
  font-size: 13px;
  color: #606266;
}
.upload-text em {
  color: #409eff;
  font-style: normal;
}
.upload-hint {
  margin-top: 4px;
  font-size: 12px;
  color: #a8abb2;
}
.upload-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}
.uploaded {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: #f0f9eb;
  border: 1px solid #c2e7b0;
  border-radius: 8px;
}
.file-icon {
  color: #67c23a;
  flex-shrink: 0;
}
.file-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  color: #303133;
}
.file-size {
  font-size: 12px;
  color: #909399;
  flex-shrink: 0;
}
.upload-progress {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #606266;
}
.upload-progress :deep(.el-progress) {
  flex: 1;
}
</style>
