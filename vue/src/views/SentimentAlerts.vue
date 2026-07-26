<template>
  <div class="alert-page">
    <el-row :gutter="20">
      <el-col :span="16">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>病害预警中心</span>
              <div>
                <el-button @click="handleCheck" :loading="checking">立即检测</el-button>
                <el-button @click="markAllRead">全部已读</el-button>
              </div>
            </div>
          </template>
          <div class="alert-scroll">
            <el-empty v-if="!alerts.length" description="暂无预警，识别并分析病害后自动检测" />
            <el-timeline v-else>
              <el-timeline-item v-for="alert in alerts" :key="alert.id"
                :type="levelType(alert.level)" :timestamp="formatTime(alert.createdAt)">
                <div class="alert-item" :class="{ unread: alert.status === 0 }">
                  <div class="alert-title">
                    <el-tag :type="levelType(alert.level)" size="small">{{ levelLabel(alert.level) }}</el-tag>
                    <span>{{ alert.title }}</span>
                    <el-button v-if="alert.status === 0" link type="primary" @click="markRead(alert.id)">标为已读</el-button>
                  </div>
                  <p class="alert-content">{{ alert.content }}</p>
                </div>
              </el-timeline-item>
            </el-timeline>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <template #header><span>预警说明</span></template>
          <div class="info">
            <p><b>病害占比预警：</b>疑似病害占比过高时触发。</p>
            <p><b>低置信度提醒：</b>模型置信度偏低时提示人工复核。</p>
            <p><b>病害热点提醒：</b>某病害类别连续高频出现时触发。</p>
            <p><b>实时推送：</b>通过 WebSocket 实时通知。</p>
            <p class="tip">该页用于把识别记录转化为可解释的风险提示。</p>
          </div>
        </el-card>
        <el-card shadow="hover" style="margin-top:16px">
          <template #header><span>未读预警</span></template>
          <div class="unread-count">{{ unreadCount }}</div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { checkAlerts, getAlerts, markAlertRead, markAllAlertsRead } from '../api'
import { connectWebSocket, disconnectWebSocket } from '../utils/websocket'

const alerts = ref([])
const unreadCount = ref(0)
const checking = ref(false)

onMounted(() => {
  loadAlerts()
  connectWebSocket('/topic/alerts', () => loadAlerts())
})

onUnmounted(() => disconnectWebSocket())

async function loadAlerts() {
  const data = await getAlerts()
  alerts.value = data.list
  unreadCount.value = data.unreadCount
}

async function handleCheck() {
  checking.value = true
  try {
    await checkAlerts()
    await loadAlerts()
    ElMessage.success('预警检测完成')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    checking.value = false
  }
}

async function markRead(id) {
  await markAlertRead(id)
  loadAlerts()
}

async function markAllRead() {
  await markAllAlertsRead()
  loadAlerts()
}

function levelType(level) {
  return { danger: 'danger', warning: 'warning', info: 'primary' }[level] || 'info'
}

function levelLabel(level) {
  return { danger: '严重', warning: '警告', info: '提示' }[level] || level
}

function formatTime(t) {
  return t ? String(t).replace('T', ' ').substring(0, 19) : ''
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.alert-scroll {
  max-height: calc(100vh - 190px);
  min-height: 360px;
  overflow-y: auto;
  padding-right: 8px;
}
.alert-scroll :deep(.el-timeline) { padding-left: 4px; }
.alert-item.unread { background: #fef0f0; padding: 8px; border-radius: 6px; }
.alert-title { display: flex; align-items: center; gap: 8px; font-weight: bold; }
.alert-content { margin-top: 6px; color: #606266; font-size: 13px; }
.info p { margin-bottom: 10px; font-size: 13px; color: #606266; line-height: 1.6; }
.tip { color: #e6a23c; }
.unread-count { font-size: 48px; font-weight: bold; color: #dc2626; text-align: center; padding: 20px; }
</style>
