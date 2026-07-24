<template>
  <div class="model-page">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span>已完成模型实验</span>
          <el-tag type="success">当前接入：蒸馏学生模型</el-tag>
        </div>
      </template>
      <el-alert
        title="这里展示的是 Python 侧已经训练完成并接入系统的病害识别模型，不提供 Web 端重新训练入口。"
        type="info"
        show-icon
        :closable="false"
      />
      <el-descriptions :column="3" border style="margin-top:16px">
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

    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>泛化能力对比</span></template>
          <div ref="accuracyChart" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>关键实验结论</span></template>
          <el-timeline>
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

    <el-row :gutter="20" style="margin-top:20px">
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
        <el-card shadow="hover">
          <template #header><span>可视化入口说明</span></template>
          <div class="info">
            <p><b>病灶热力图：</b>在「病害识别」页面打开 Grad-CAM 开关，上传图片后可查看模型关注区域。</p>
            <p><b>混淆矩阵：</b>Python 评估脚本已输出到项目 A 的 evaluation 目录，可用于论文和报告插图。</p>
            <p><b>当前权重：</b><code>F:\F\F\xxq6\code\outputs\common_mixed_pretrained_aug\weights\distill\best.pt</code></p>
            <p><b>当前配置：</b><code>F:\F\F\xxq6\code\config\config_common_mixed_pretrained_aug.yaml</code></p>
          </div>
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
    xAxis: { type: 'category', data: experiments.map(item => item.name), axisLabel: { rotate: 20 } },
    yAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' } },
    series: [{
      type: 'bar',
      data: experiments.map(item => item.accuracy),
      itemStyle: {
        color: params => ['#f56c6c', '#409eff', '#67c23a'][params.dataIndex]
      },
      label: { show: true, position: 'top', formatter: '{c}%' }
    }]
  })
}

function resizeChart() {
  chart?.resize()
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.chart { height: 320px; }
.info p { margin-bottom: 12px; font-size: 13px; color: #606266; line-height: 1.7; }
.info code {
  display: inline-block;
  max-width: 100%;
  padding: 2px 6px;
  background: #f5f7fa;
  border-radius: 4px;
  color: #303133;
  word-break: break-all;
}
</style>
