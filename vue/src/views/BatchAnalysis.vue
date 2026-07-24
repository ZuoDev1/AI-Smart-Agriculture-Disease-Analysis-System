<template>
  <div class="batch-page">
    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>批量农业文本研判</span></template>
          <el-input v-model="inputText" type="textarea" :rows="12"
            placeholder="每行一条农业文本，或上传 CSV/TXT 文件" />
          <div class="actions">
            <el-upload :auto-upload="false" :show-file-list="false" accept=".txt,.csv" :on-change="handleFile">
              <el-button type="info">上传文件</el-button>
            </el-upload>
            <el-checkbox v-model="saveResults">保存到数据库</el-checkbox>
            <el-button type="primary" :loading="loading" @click="handleBatch">开始批量研判</el-button>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>研判结果（{{ results.length }} 条）</span>
              <el-button v-if="results.length" size="small" @click="exportLocal">导出 CSV</el-button>
            </div>
          </template>
          <el-table :data="results" stripe max-height="500" v-loading="loading">
            <el-table-column type="index" width="50" />
            <el-table-column prop="text" label="文本" show-overflow-tooltip min-width="180" />
            <el-table-column prop="category" label="主题" width="100" />
            <el-table-column label="风险倾向" width="100">
              <template #default="{ row }">{{ riskLabel(row.sentiment, row.sentiment_label) }}</template>
            </el-table-column>
            <el-table-column label="置信度" width="90">
              <template #default="{ row }">{{ percent(row.category_confidence) }}%</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { batchAnalyzeTexts, uploadBatchFile } from '../api'

const inputText = ref('')
const saveResults = ref(false)
const loading = ref(false)
const results = ref([])

async function handleBatch() {
  const texts = inputText.value.split('\n').map(t => t.trim()).filter(Boolean)
  if (!texts.length) {
    ElMessage.warning('请输入或上传文本')
    return
  }
  loading.value = true
  try {
    results.value = await batchAnalyzeTexts(texts, saveResults.value)
    ElMessage.success(`研判完成 ${results.value.length} 条`)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function handleFile(uploadFile) {
  loading.value = true
  try {
    const data = await uploadBatchFile(uploadFile.raw, saveResults.value)
    results.value = data.results
    inputText.value = data.results.map(r => r.text).join('\n')
    ElMessage.success(`文件解析并研判 ${data.total} 条`)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function exportLocal() {
  const header = '文本,主题,风险倾向,主题置信度,关键词\n'
  const rows = results.value.map(r =>
    `"${(r.text || '').replace(/"/g, '""')}",${r.category},${riskLabel(r.sentiment, r.sentiment_label)},${r.category_confidence},"${(r.keywords || []).join(',')}"`
  ).join('\n')
  const blob = new Blob(['\uFEFF' + header + rows], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = 'agri_text_analysis.csv'
  a.click()
}

function riskLabel(value, fallback) {
  return { positive: '低风险', negative: '高风险', neutral: '需复核' }[value] || fallback || '未知'
}

function percent(value) {
  return Math.round(Number(value || 0) * 1000) / 10
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.actions { margin-top: 12px; display: flex; gap: 12px; align-items: center; }
</style>
