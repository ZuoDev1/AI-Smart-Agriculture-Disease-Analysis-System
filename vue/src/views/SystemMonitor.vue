<template>
  <div class="monitor-page">
    <el-row :gutter="20">
      <el-col :span="8" v-for="svc in services" :key="svc.name">
        <el-card shadow="hover" class="svc-card">
          <div class="svc-icon" :class="svc.status">{{ svc.icon }}</div>
          <div class="svc-name">{{ svc.name }}</div>
          <el-tag :type="svc.status === 'UP' ? 'success' : 'danger'">{{ svc.status }}</el-tag>
          <p class="svc-detail">{{ svc.detail }}</p>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="hover" style="margin-top:20px">
      <template #header>
        <div class="card-header">
          <span>系统技术栈</span>
          <el-button @click="refresh" :loading="loading">刷新状态</el-button>
        </div>
      </template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="API 文档">
          <el-link type="primary" href="http://localhost:8080/swagger-ui.html" target="_blank">Swagger UI</el-link>
        </el-descriptions-item>
        <el-descriptions-item label="健康检查">
          <el-link type="primary" href="http://localhost:8080/actuator/health" target="_blank">/actuator/health</el-link>
        </el-descriptions-item>
        <el-descriptions-item label="识别模型">MobileViT 蒸馏学生模型</el-descriptions-item>
        <el-descriptions-item label="病害类别">common_mixed_27</el-descriptions-item>
        <el-descriptions-item label="实时通信">WebSocket + STOMP</el-descriptions-item>
        <el-descriptions-item label="大模型对接">OpenAI 兼容 API（DeepSeek/Qwen）</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getMonitorStatus } from '../api'

const loading = ref(false)
const services = ref([
  { name: 'MySQL 数据库', icon: 'DB', status: 'UNKNOWN', detail: '' },
  { name: '病害识别服务', icon: 'AI', status: 'UNKNOWN', detail: '' },
  { name: 'Java 后端', icon: 'API', status: 'UP', detail: 'Port 8080' }
])

onMounted(() => refresh())

async function refresh() {
  loading.value = true
  try {
    const data = await getMonitorStatus()
    const mysql = data.mysql || {}
    const disease = data.diseaseService || {}
    services.value[0].status = mysql.status || 'DOWN'
    services.value[0].detail = mysql.catalog || mysql.error || ''
    services.value[1].status = disease.status || 'DOWN'
    services.value[1].detail = disease.status === 'UP'
      ? `${disease.model || 'model'} / ${disease.classSet || ''} / ${disease.classes || ''} 类 / ${disease.device || ''}`
      : (disease.error || '请启动 8001 病害识别服务')
    services.value[2].status = 'UP'
  } catch (e) {
    services.value[0].status = 'DOWN'
    services.value[1].status = 'DOWN'
    services.value[1].detail = e.message || ''
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.svc-card { text-align: center; padding: 10px; }
.svc-icon {
  width: 44px;
  height: 44px;
  line-height: 44px;
  margin: 0 auto 8px;
  border-radius: 8px;
  background: #eef5ff;
  color: #166534;
  font-weight: 700;
}
.svc-icon.UP { background: #dcfce7; color: #16a34a; }
.svc-icon.DOWN { background: #fef2f2; color: #dc2626; }
.svc-name { font-size: 16px; font-weight: bold; margin-bottom: 8px; }
.svc-detail { font-size: 12px; color: #909399; margin-top: 8px; min-height: 18px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>
