<template>
  <div class="model-page">
    <el-card shadow="hover" class="overview-card">
      <template #header>
        <div class="card-header">
          <div>
            <span>已完成模型实验</span>
            <p>当前 Web 系统已接入 Python 侧训练完成的蒸馏学生模型</p>
          </div>
          <el-tag type="success" effect="dark">当前接入：蒸馏学生模型</el-tag>
        </div>
      </template>

      <el-descriptions :column="3" border>
        <el-descriptions-item label="模型角色">Student / Distill</el-descriptions-item>
        <el-descriptions-item label="识别类别">27 类</el-descriptions-item>
        <el-descriptions-item label="测试集">PlantDoc test</el-descriptions-item>
        <el-descriptions-item label="训练数据">PlantVillage + PlantDoc common mixed</el-descriptions-item>
        <el-descriptions-item label="增强策略">ImageNet 预训练 + Mixup/CutMix</el-descriptions-item>
        <el-descriptions-item label="总体准确率">66.81%</el-descriptions-item>
        <el-descriptions-item label="Macro F1">60.56%</el-descriptions-item>
        <el-descriptions-item label="Weighted F1">66.84%</el-descriptions-item>
        <el-descriptions-item label="模型权重">common_mixed_pretrained_aug / distill / best.pt</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-row :gutter="20" class="section-row">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>泛化能力对比</span></template>
          <div ref="accuracyChart" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>关键实验结论</span></template>
          <el-timeline class="experiment-timeline">
            <el-timeline-item type="danger" timestamp="PV-only baseline">
              PlantVillage 标准图像训练后直接迁移到 PlantDoc，准确率约 12.77%，说明真实场景泛化不足。
            </el-timeline-item>
            <el-timeline-item type="warning" timestamp="Mixed baseline">
              加入共同类别的 PlantDoc 真实图像后，模型开始学习真实采集分布。
            </el-timeline-item>
            <el-timeline-item type="success" timestamp="Pretrained + Aug">
              使用 ImageNet 预训练和 Mixup/CutMix 后，PlantDoc test 准确率提升到 65.53%。
            </el-timeline-item>
            <el-timeline-item type="primary" timestamp="Distilled student">
              当前 GUI 调用该学生模型，PlantDoc test 准确率为 66.81%，推理更适合系统部署。
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="section-row">
      <el-col :span="14">
        <el-card shadow="hover">
          <template #header><span>类别表现摘录</span></template>
          <el-table :data="classRows" stripe>
            <el-table-column prop="name" label="类别" min-width="160" />
            <el-table-column prop="precision" label="Precision" width="110" />
            <el-table-column prop="recall" label="Recall" width="110" />
            <el-table-column prop="f1" label="F1-score" width="110" />
            <el-table-column prop="note" label="说明" min-width="170" />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="hover" class="matrix-card">
          <template #header>
            <div class="card-header compact">
              <span>蒸馏模型混淆矩阵</span>
              <el-tag size="small" type="info">PlantDoc test</el-tag>
            </div>
          </template>
          <el-image
            class="confusion-image"
            src="/model/distill_confusion_matrix.png"
            alt="蒸馏学生模型在 PlantDoc test 上的混淆矩阵"
            fit="contain"
            lazy
            :preview-src-list="['/model/distill_confusion_matrix.png']"
            preview-teleported
          >
            <template #error>
              <el-empty description="混淆矩阵图片未找到" />
            </template>
          </el-image>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'

const accuracyChart = ref(null)
let chart = null

const experiments = [
  { name: 'PV-only baseline', accuracy: 12.77 },
  { name: 'Mixed baseline', accuracy: 65.53 },
  { name: 'Distilled student', accuracy: 66.81 }
]

const classRows = [
  { name: '葡萄黑腐病', precision: '100.00%', recall: '100.00%', f1: '100.00%', note: '真实场景迁移表现稳定' },
  { name: '番茄黄化曲叶病毒病', precision: '93.33%', recall: '93.33%', f1: '93.33%', note: '大样本类别收益明显' },
  { name: '玉米灰斑病', precision: '0.00%', recall: '0.00%', f1: '0.00%', note: '样本过少，后续应重点补采' },
  { name: '马铃薯晚疫病', precision: '30.77%', recall: '50.00%', f1: '38.10%', note: '与早疫病仍有混淆' },
  { name: '番茄花叶病毒病', precision: '66.67%', recall: '20.00%', f1: '30.77%', note: '需要增加真实场景样本' }
]

onMounted(async () => {
  await nextTick()
  renderAccuracyChart()
  window.addEventListener('resize', resizeChart)
})

onUnmounted(() => {
  chart?.dispose()
  window.removeEventListener('resize', resizeChart)
})

function renderAccuracyChart() {
  if (!accuracyChart.value) return
  chart = echarts.init(accuracyChart.value)
  chart.setOption({
    tooltip: { trigger: 'axis', formatter: '{b}: {c}%' },
    grid: { left: 50, right: 20, top: 25, bottom: 70 },
    xAxis: {
      type: 'category',
      data: experiments.map(item => item.name),
      axisLabel: { rotate: 18, color: '#64748b' },
      axisLine: { lineStyle: { color: '#cbd5e1' } }
    },
    yAxis: {
      type: 'value',
      max: 100,
      axisLabel: { formatter: '{value}%', color: '#64748b' },
      splitLine: { lineStyle: { color: '#e2e8f0' } }
    },
    series: [{
      type: 'bar',
      data: experiments.map(item => item.accuracy),
      barWidth: 54,
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: params => ['#dc2626', '#166534', '#22c55e'][params.dataIndex]
      },
      label: { show: true, position: 'top', formatter: '{c}%', color: '#334155' }
    }]
  })
}

function resizeChart() {
  chart?.resize()
}
</script>

<style scoped>
.model-page { min-width: 980px; }
.section-row { margin-top: 20px; }
.card-header { display: flex; justify-content: space-between; align-items: center; gap: 12px; }
.card-header p { margin-top: 3px; color: #64748b; font-size: 12px; font-weight: 400; }
.card-header.compact { align-items: center; }
.overview-card :deep(.el-descriptions__label) {
  background: #f1f5f3;
  color: #334155;
  font-weight: 700;
}
.overview-card :deep(.el-descriptions__content) {
  color: #1f2937;
}
.chart { height: 320px; }
.experiment-timeline { padding: 6px 8px 0; }
.matrix-card :deep(.el-card__body) {
  padding: 12px;
}
.confusion-image {
  width: 100%;
  height: 355px;
  display: block;
  border-radius: 6px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  cursor: zoom-in;
}
</style>
