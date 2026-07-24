<template>
  <div class="disease-page">
    <el-row :gutter="20">
      <el-col :span="9">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>叶片图片识别</span>
              <el-switch v-model="gradcam" active-text="Grad-CAM" />
            </div>
          </template>

          <el-upload
            class="uploader"
            drag
            :auto-upload="false"
            :show-file-list="false"
            accept="image/*"
            :on-change="handleFileChange"
          >
            <img v-if="previewUrl" :src="previewUrl" class="preview" />
            <div v-else class="upload-empty">
              <el-icon :size="42"><UploadFilled /></el-icon>
              <p>拖拽或点击上传叶片图片</p>
            </div>
          </el-upload>

          <div class="actions">
            <el-button type="primary" :loading="loading" :disabled="!selectedFile" @click="handleRecognize">
              开始识别
            </el-button>
            <el-button :disabled="!selectedFile || loading" @click="clearImage">清空</el-button>
          </div>
        </el-card>

        <el-card shadow="hover" class="classes-card">
          <template #header><span>模型类别体系</span></template>
          <div class="class-tags">
            <el-tag v-for="item in classes" :key="item.classId" :type="item.isHealthy ? 'success' : 'info'" effect="plain">
              {{ item.classId }}. {{ item.nameZh }}
            </el-tag>
          </div>
        </el-card>
      </el-col>

      <el-col :span="15">
        <el-card shadow="hover" v-if="result">
          <template #header>
            <div class="card-header">
              <span>识别结果</span>
              <el-button size="small" type="success" @click="downloadRecord(result.recordId)">导出记录</el-button>
            </div>
          </template>

          <div class="result-layout">
            <div>
              <div class="top-result">
                <el-tag :type="result.healthy ? 'success' : 'danger'" size="large">
                  {{ result.healthy ? '健康' : '疑似病害' }}
                </el-tag>
                <h3>{{ result.top1.nameZh }}</h3>
                <p>{{ result.top1.nameEn }}</p>
                <el-progress :percentage="percent(result.top1.confidence)" :stroke-width="12" />
              </div>

              <el-table :data="result.top3" size="small" class="top-table">
                <el-table-column prop="classId" label="类别" width="70" />
                <el-table-column prop="nameZh" label="名称" min-width="160" />
                <el-table-column label="置信度" width="120">
                  <template #default="{ row }">{{ percent(row.confidence) }}%</template>
                </el-table-column>
              </el-table>
            </div>

            <div class="gradcam-wrap">
              <div class="panel-title">病灶热力图（Grad-CAM）</div>
              <div class="gradcam-panel">
                <img v-if="result.gradcamImage" :src="result.gradcamImage" />
                <el-empty v-else description="未生成热力图" />
              </div>
            </div>
          </div>

          <el-descriptions :column="1" border class="guide">
            <el-descriptions-item label="症状说明">{{ result.symptoms }}</el-descriptions-item>
            <el-descriptions-item label="防治建议">{{ result.treatment }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
        <el-empty v-else description="上传图片后查看识别结果" />

        <el-card shadow="hover" class="history-card">
          <template #header>
            <div class="card-header">
              <span>最近识别记录</span>
              <el-button size="small" @click="loadHistory">刷新</el-button>
            </div>
          </template>
          <el-table :data="history" stripe size="small" v-loading="historyLoading">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="predictedNameZh" label="识别类别" min-width="150" />
            <el-table-column label="置信度" width="110">
              <template #default="{ row }">{{ percent(row.confidence) }}%</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.isHealthy === 1 ? 'success' : 'danger'" size="small">
                  {{ row.isHealthy === 1 ? '健康' : '病害' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="170">
              <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button link type="primary" @click="downloadRecord(row.id)">导出</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { exportDiseaseRecord, getDiseaseClasses, getDiseaseHistory, recognizeDisease } from '../api'

const selectedFile = ref(null)
const previewUrl = ref('')
const gradcam = ref(true)
const loading = ref(false)
const historyLoading = ref(false)
const result = ref(null)
const classes = ref([])
const history = ref([])

onMounted(async () => {
  await Promise.all([loadClasses(), loadHistory()])
})

function handleFileChange(uploadFile) {
  selectedFile.value = uploadFile.raw
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = URL.createObjectURL(uploadFile.raw)
  result.value = null
}

function clearImage() {
  selectedFile.value = null
  result.value = null
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = ''
}

async function handleRecognize() {
  if (!selectedFile.value) {
    ElMessage.warning('请先上传图片')
    return
  }
  loading.value = true
  try {
    result.value = await recognizeDisease(selectedFile.value, gradcam.value)
    ElMessage.success('识别完成')
    await loadHistory()
  } catch (e) {
    ElMessage.error(e.message || '识别失败，请确认 Python 病害识别服务已启动')
  } finally {
    loading.value = false
  }
}

async function loadClasses() {
  try {
    classes.value = await getDiseaseClasses()
  } catch (e) {
    console.warn(e)
  }
}

async function loadHistory() {
  historyLoading.value = true
  try {
    const data = await getDiseaseHistory({ page: 1, size: 8 })
    history.value = data.list || []
  } catch (e) {
    console.warn(e)
  } finally {
    historyLoading.value = false
  }
}

async function downloadRecord(id) {
  try {
    const blob = await exportDiseaseRecord(id)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `disease_record_${id}.zip`
    a.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error(e.message || '导出失败')
  }
}

function percent(value) {
  const n = Number(value || 0)
  return Math.round(n * 1000) / 10
}

function formatTime(t) {
  if (!t) return ''
  return String(t).replace('T', ' ').substring(0, 19)
}
</script>

<style scoped>
.disease-page { min-width: 980px; }
.card-header { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.uploader :deep(.el-upload), .uploader :deep(.el-upload-dragger) { width: 100%; }
.uploader :deep(.el-upload-dragger) {
  height: 300px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  overflow: hidden;
}
.preview { width: 100%; height: 100%; object-fit: contain; display: block; background: #f5f7fa; }
.upload-empty { color: #909399; text-align: center; }
.upload-empty p { margin-top: 12px; }
.actions { margin-top: 16px; display: flex; gap: 10px; }
.classes-card, .history-card { margin-top: 20px; }
.class-tags { display: flex; flex-wrap: wrap; gap: 8px; max-height: 240px; overflow-y: auto; }
.result-layout { display: grid; grid-template-columns: minmax(320px, 1fr) 360px; gap: 20px; align-items: start; }
.top-result h3 { font-size: 24px; margin: 12px 0 4px; color: #303133; }
.top-result p { color: #606266; margin-bottom: 14px; }
.top-table { margin-top: 18px; }
.panel-title { font-size: 14px; color: #606266; margin-bottom: 8px; font-weight: 600; }
.gradcam-panel {
  height: 320px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: #f5f7fa;
}
.gradcam-panel img { width: 100%; height: 100%; object-fit: contain; }
.guide { margin-top: 20px; }
@media (max-width: 1200px) {
  .result-layout { grid-template-columns: 1fr; }
  .gradcam-panel { width: 100%; }
}
</style>
