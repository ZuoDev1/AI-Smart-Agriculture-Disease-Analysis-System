<template>
  <div class="analysis-page">
    <el-row :gutter="20">
      <el-col :span="14">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>农业文本研判</span>
              <div>
                <el-button @click="handlePreprocess" :loading="preprocessLoading">预处理预览</el-button>
                <el-button type="primary" :loading="loading" @click="handleAnalyze">开始研判</el-button>
              </div>
            </div>
          </template>
          <el-input
            v-model="inputText"
            type="textarea"
            :rows="10"
            placeholder="请输入农业资讯、病害描述、田间巡检记录或防治建议文本"
          />
          <div class="examples">
            <span class="label">快速示例：</span>
            <el-tag v-for="ex in examples" :key="ex" class="example-tag" @click="inputText = ex" effect="plain">
              {{ ex.substring(0, 26) }}...
            </el-tag>
          </div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="hover" v-if="result">
          <template #header><span>研判结果</span></template>
          <div class="result-section">
            <h4>主题分类</h4>
            <el-tag type="primary" size="large">{{ result.category }}</el-tag>
            <el-progress :percentage="Math.round(result.category_confidence * 100)" :stroke-width="10" style="margin-top: 8px" />
          </div>
          <div class="result-section">
            <h4>风险倾向</h4>
            <el-tag :type="riskType" size="large">{{ riskLabel }}</el-tag>
            <el-progress :percentage="Math.round((result.sentiment_confidence || 0) * 100)" :stroke-width="10"
              :color="riskColor" style="margin-top: 8px" />
          </div>
          <div class="result-section">
            <h4>关键词</h4>
            <el-tag v-for="kw in result.keywords" :key="kw" class="kw-tag" effect="plain">{{ kw }}</el-tag>
          </div>
          <div class="result-section" v-if="result.category_probs">
            <h4>主题概率分布</h4>
            <div ref="probChart" class="mini-chart"></div>
          </div>
          <el-button type="success" style="margin-top: 12px" @click="handleSave" :loading="saving">
            保存研判结果
          </el-button>
        </el-card>
        <el-empty v-else description="输入农业文本后点击研判" />
      </el-col>
    </el-row>

    <el-card v-if="preprocessResult" shadow="hover" style="margin-top:20px">
      <template #header><span>文本预处理结果</span></template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="清洗后文本" :span="2">{{ preprocessResult.cleaned }}</el-descriptions-item>
        <el-descriptions-item label="分词数量">{{ preprocessResult.token_count }}</el-descriptions-item>
        <el-descriptions-item label="关键词">{{ (preprocessResult.keywords || []).join('、') }}</el-descriptions-item>
        <el-descriptions-item label="分词结果" :span="2">
          <el-tag v-for="w in preprocessResult.tokens" :key="w" size="small" style="margin:2px">{{ w }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { analyzeAndSave, analyzeText, preprocessText } from '../api'

const inputText = ref('')
const result = ref(null)
const preprocessResult = ref(null)
const loading = ref(false)
const preprocessLoading = ref(false)
const saving = ref(false)
const probChart = ref(null)
let chart = null

const examples = [
  '近期连续降雨后，番茄叶片出现褐色斑点并伴随黄化，需要判断是否存在病害扩散风险。',
  '玉米叶片出现灰褐色长条斑，田间湿度较高，建议安排复核和防治。',
  '葡萄叶片局部黑褐色病斑增多，部分叶缘干枯，应重点关注黑腐病。',
  '巡检记录显示大部分叶片健康，仅少量样本识别置信度偏低，需要人工复核。'
]

const riskLabel = computed(() => {
  const value = result.value?.sentiment
  return { positive: '低风险', negative: '高风险', neutral: '需复核' }[value] || result.value?.sentiment_label || '未知'
})

const riskType = computed(() => {
  const value = result.value?.sentiment
  return { positive: 'success', negative: 'danger', neutral: 'warning' }[value] || 'info'
})

const riskColor = computed(() => {
  const value = result.value?.sentiment
  return { positive: '#67c23a', negative: '#f56c6c', neutral: '#e6a23c' }[value] || '#409eff'
})

async function handlePreprocess() {
  if (!inputText.value.trim()) {
    ElMessage.warning('请输入文本')
    return
  }
  preprocessLoading.value = true
  try {
    preprocessResult.value = await preprocessText(inputText.value)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    preprocessLoading.value = false
  }
}

async function handleAnalyze() {
  if (!inputText.value.trim()) {
    ElMessage.warning('请输入文本内容')
    return
  }
  loading.value = true
  try {
    result.value = await analyzeText(inputText.value)
    await nextTick()
    renderProbChart()
  } catch (e) {
    ElMessage.error(e.message || '研判失败，请确认 Python 文本服务已启动')
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  saving.value = true
  try {
    await analyzeAndSave(inputText.value)
    ElMessage.success('研判结果已保存')
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function renderProbChart() {
  if (!probChart.value || !result.value?.category_probs) return
  if (chart) chart.dispose()
  chart = echarts.init(probChart.value)
  const probs = result.value.category_probs
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, bottom: 45, top: 10 },
    xAxis: { type: 'category', data: Object.keys(probs), axisLabel: { rotate: 30 } },
    yAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' } },
    series: [{
      type: 'bar',
      data: Object.values(probs).map(v => Number(v * 100).toFixed(1)),
      itemStyle: { color: '#409eff' }
    }]
  })
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.examples { margin-top: 12px; display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
.label { font-size: 13px; color: #909399; }
.example-tag { cursor: pointer; }
.result-section { margin-bottom: 20px; }
.result-section h4 { margin-bottom: 8px; color: #606266; font-size: 14px; }
.kw-tag { margin: 0 6px 6px 0; }
.mini-chart { height: 200px; }
</style>
