<template>
  <div class="collection-page">
    <el-row :gutter="20">
      <el-col :span="14">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>农业资讯数据源</span>
              <el-button type="primary" :loading="allLoading" @click="handleStartAll">
                一键采集全部
              </el-button>
            </div>
          </template>
          <el-table :data="sources" stripe v-loading="loading" height="520">
            <el-table-column prop="name" label="名称" width="150" />
            <el-table-column prop="sourceType" label="类型" width="90">
              <template #default="{ row }">
                <el-tag size="small">{{ typeMap[row.sourceType] || row.sourceType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="category" label="主题" width="100" />
            <el-table-column prop="description" label="说明" show-overflow-tooltip />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" size="small" :loading="row._loading" @click="handleStart(row)">
                  采集
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="hover">
          <template #header><span>采集任务记录</span></template>
          <div class="task-scroll">
            <el-timeline v-if="tasks.length">
              <el-timeline-item v-for="task in tasks" :key="task.id"
                :type="statusType(task.status)" :timestamp="formatTime(task.createdAt)" placement="top">
                <p>{{ task.sourceName || '全部数据源' }}</p>
                <p class="task-detail">
                  状态：{{ statusMap[task.status] }}
                  <span v-if="task.successCount"> | 采集 {{ task.successCount }} 条</span>
                </p>
                <p v-if="task.errorMsg" class="error-msg">{{ task.errorMsg }}</p>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无采集记录" />
          </div>
        </el-card>

        <el-card shadow="hover" style="margin-top: 20px">
          <template #header><span>实时采集进度（WebSocket）</span></template>
          <div v-if="progress.message">
            <p>{{ progress.message }}</p>
            <el-progress :percentage="progress.percent" :status="progress.status" />
          </div>
          <el-empty v-else description="启动采集后实时显示进度" :image-size="60" />
        </el-card>

        <el-card shadow="hover" style="margin-top: 20px">
          <template #header><span>采集说明</span></template>
          <div class="info-text">
            <p><b>农业资讯源：</b>可对接农业农村部、地方农业资讯、病虫害预警等公开信息源。</p>
            <p><b>本地样本：</b>可导入巡检记录、病害描述、防治建议等 CSV/TXT 样本。</p>
            <p><b>流程：</b>采集 → 入库 → 文本研判 → 生成报告或预警参考。</p>
            <p class="tip">如果采集失败，请先确认 Python 环境依赖已安装，尤其是 feedparser、beautifulsoup4、requests。</p>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getSources, getTasks, startAllCollection, startCollection } from '../api'
import { connectWebSocket, disconnectWebSocket } from '../utils/websocket'

const sources = ref([])
const tasks = ref([])
const loading = ref(false)
const allLoading = ref(false)
const progress = ref({ message: '', percent: 0, status: '' })

const typeMap = { rss: 'RSS', news: '资讯', comment: '样本' }
const statusMap = { pending: '等待中', running: '运行中', success: '成功', failed: '失败' }

onMounted(() => {
  loadSources()
  loadTasks()
  connectWebSocket('/topic/task-progress', (data) => {
    progress.value = {
      message: data.message,
      percent: data.progress,
      status: data.status === 'success' ? 'success' : data.status === 'failed' ? 'exception' : ''
    }
    if (data.status === 'success' || data.status === 'failed') {
      loadTasks()
      allLoading.value = false
      sources.value.forEach(s => { s._loading = false })
    }
  })
})

onUnmounted(() => disconnectWebSocket())

async function loadSources() {
  loading.value = true
  try {
    sources.value = await getSources()
  } catch (e) {
    ElMessage.error('加载数据源失败')
  } finally {
    loading.value = false
  }
}

async function loadTasks() {
  try {
    tasks.value = await getTasks()
  } catch (e) {
    // ignore
  }
}

async function handleStart(row) {
  row._loading = true
  progress.value = { message: '任务已提交...', percent: 5, status: '' }
  try {
    await startCollection(row.id)
    ElMessage.success(`「${row.name}」采集任务已启动`)
  } catch (e) {
    ElMessage.error(e.message || '采集失败')
    row._loading = false
  }
}

async function handleStartAll() {
  allLoading.value = true
  progress.value = { message: '任务已提交...', percent: 5, status: '' }
  try {
    await startAllCollection()
    ElMessage.success('采集任务已启动，请查看实时进度')
  } catch (e) {
    ElMessage.error(e.message || '采集失败')
    allLoading.value = false
  }
}

function statusType(status) {
  return { success: 'success', failed: 'danger', running: 'primary' }[status] || 'info'
}

function formatTime(t) {
  return t ? String(t).replace('T', ' ').substring(0, 19) : ''
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.task-scroll {
  max-height: 420px;
  min-height: 260px;
  overflow-y: auto;
  padding-right: 8px;
}
.task-scroll :deep(.el-timeline) { padding-left: 4px; }
.task-detail { font-size: 13px; color: #909399; }
.error-msg { font-size: 12px; color: #dc2626; white-space: pre-wrap; }
.info-text p { margin-bottom: 8px; font-size: 13px; color: #606266; line-height: 1.6; }
.tip { color: #e6a23c; margin-top: 12px; }
</style>
