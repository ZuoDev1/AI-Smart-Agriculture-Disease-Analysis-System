<template>
  <div class="dashboard">
    <el-row :gutter="20" class="stat-cards">
      <el-col :span="6" v-for="card in statCards" :key="card.title">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon" :style="{ background: card.color }">
            <el-icon :size="28"><component :is="card.icon" /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ card.value }}</div>
            <div class="stat-title">{{ card.title }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>病害类别分布 TOP10</span></template>
          <div v-if="hasDiseaseData" ref="diseaseChart" class="chart"></div>
          <el-empty v-else description="暂无识别记录" :image-size="90" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>健康 / 疑似病害占比</span></template>
          <div v-if="hasHealthData" ref="healthChart" class="chart"></div>
          <el-empty v-else description="暂无健康状态统计" :image-size="90" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="14">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>识别趋势</span>
              <el-select v-model="trendRange" size="small" style="width: 110px" @change="loadTrendData">
                <el-option label="当天" value="day" />
                <el-option label="近 7 天" value="week" />
                <el-option label="近 30 天" value="month" />
              </el-select>
            </div>
          </template>
          <div ref="trendChart" class="chart" v-loading="trendLoading"></div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="hover">
          <template #header><span>低置信度复核队列</span></template>
          <el-table :data="lowConfidenceRecords" size="small" height="320">
            <el-table-column prop="predictedNameZh" label="识别类别" min-width="130" show-overflow-tooltip />
            <el-table-column label="置信度" width="90">
              <template #default="{ row }">{{ percent(row.confidence) }}%</template>
            </el-table-column>
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.isHealthy === 1 ? 'success' : 'danger'" size="small">
                  {{ row.isHealthy === 1 ? '健康' : '病害' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header><span>最近识别记录</span></template>
          <el-table :data="recentRecords" stripe size="small">
            <el-table-column prop="originalFilename" label="图片文件" min-width="180" show-overflow-tooltip />
            <el-table-column prop="predictedNameZh" label="识别类别" min-width="180" />
            <el-table-column label="置信度" width="110">
              <template #default="{ row }">{{ percent(row.confidence) }}%</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.isHealthy === 1 ? 'success' : 'danger'" size="small">
                  {{ row.isHealthy === 1 ? '健康' : '疑似病害' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="170">
              <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import { getDashboardStats, getTrendData } from '../api'

const diseaseChart = ref(null)
const healthChart = ref(null)
const trendChart = ref(null)
const trendRange = ref('week')
const trendLoading = ref(false)
const diseaseDistribution = ref([])
const healthDistribution = ref([])
const recentRecords = ref([])
const lowConfidenceRecords = ref([])
const statCards = ref([
  { title: '累计识别', value: 0, icon: 'Picture', color: '#409eff' },
  { title: '疑似病害', value: 0, icon: 'Warning', color: '#f56c6c' },
  { title: '健康样本', value: 0, icon: 'CircleCheck', color: '#67c23a' },
  { title: '平均置信度', value: '0%', icon: 'DataLine', color: '#626aef' }
])

const hasDiseaseData = computed(() => diseaseDistribution.value.some(item => Number(item.value || item.count || 0) > 0))
const hasHealthData = computed(() => healthDistribution.value.some(item => Number(item.value || 0) > 0))

let charts = []
let trendChartInstance = null
const colors = ['#5470c6', '#91cc75', '#fac858', '#ee6666', '#73c0de', '#3ba272', '#fc8452', '#9a60b4']

onMounted(async () => {
  await loadStats()
  initTrendChart()
  await loadTrendData()
  window.addEventListener('resize', resizeCharts)
})

onUnmounted(() => {
  charts.forEach(chart => chart.dispose())
  window.removeEventListener('resize', resizeCharts)
})

async function loadStats() {
  try {
    const data = await getDashboardStats()
    statCards.value[0].value = data.totalRecords || 0
    statCards.value[1].value = data.diseasedCount || 0
    statCards.value[2].value = data.healthyCount || 0
    statCards.value[3].value = percent(data.avgConfidence || 0) + '%'

    diseaseDistribution.value = normalizeDistribution(data.diseaseDistributionForChart || data.topDiseases || [])
    healthDistribution.value = normalizeDistribution(data.healthDistribution || [])
    recentRecords.value = data.recentRecords || []
    lowConfidenceRecords.value = data.lowConfidenceRecords || []

    await nextTick()
    if (hasDiseaseData.value) initDiseaseChart(diseaseDistribution.value)
    if (hasHealthData.value) initHealthChart(healthDistribution.value)
  } catch (e) {
    console.error('加载病害统计失败', e)
  }
}

function normalizeDistribution(data) {
  return data.map(item => ({
    name: item.name || item.predictedNameZh || item.predicted_name_zh || item.disease || '未知类别',
    value: Number(item.value ?? item.count ?? 0)
  }))
}

function initDiseaseChart(data) {
  disposeChart(diseaseChart.value)
  const chart = echarts.init(diseaseChart.value)
  const sorted = [...data].sort((a, b) => a.value - b.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 110, right: 30, top: 20, bottom: 30 },
    xAxis: { type: 'value', minInterval: 1 },
    yAxis: { type: 'category', data: sorted.map(item => item.name) },
    series: [{
      type: 'bar',
      data: sorted.map(item => item.value),
      itemStyle: { color: '#409eff' },
      label: { show: true, position: 'right' }
    }]
  })
  charts.push(chart)
}

function initHealthChart(data) {
  disposeChart(healthChart.value)
  const chart = echarts.init(healthChart.value)
  chart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    color: ['#67c23a', '#f56c6c'],
    series: [{
      type: 'pie',
      radius: ['42%', '70%'],
      center: ['50%', '45%'],
      data,
      label: { formatter: '{b}\n{d}%' }
    }]
  })
  charts.push(chart)
}

function initTrendChart() {
  if (!trendChart.value) return
  trendChartInstance = echarts.init(trendChart.value)
  charts.push(trendChartInstance)
}

function updateTrendChart(data) {
  if (!trendChartInstance) return
  trendChartInstance.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 25, bottom: 35 },
    xAxis: { type: 'category', data: data.map(item => item.date || item.hour || item.name) },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      type: 'line',
      smooth: true,
      areaStyle: { opacity: 0.15 },
      data: data.map(item => item.count || item.value || 0),
      itemStyle: { color: '#409eff' }
    }]
  }, true)
}

async function loadTrendData() {
  trendLoading.value = true
  try {
    const data = await getTrendData(trendRange.value)
    updateTrendChart(data || [])
  } catch (e) {
    console.error('加载识别趋势失败', e)
  } finally {
    trendLoading.value = false
  }
}

function disposeChart(dom) {
  if (!dom) return
  const old = echarts.getInstanceByDom(dom)
  if (old) old.dispose()
}

function resizeCharts() {
  charts.forEach(chart => chart.resize())
}

function percent(value) {
  const n = Number(value || 0)
  return Math.round(n * 1000) / 10
}

function formatTime(t) {
  return t ? String(t).replace('T', ' ').substring(0, 19) : ''
}
</script>

<style scoped>
.stat-card :deep(.el-card__body) { display: flex; align-items: center; gap: 16px; width: 100%; }
.stat-icon {
  width: 56px; height: 56px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center; color: #fff;
}
.stat-value { font-size: 28px; font-weight: bold; color: #303133; }
.stat-title { font-size: 13px; color: #909399; margin-top: 4px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.chart { height: 320px; }
</style>
