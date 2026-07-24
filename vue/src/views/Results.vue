<template>
  <div class="results-page">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span>农业文本研判记录</span>
          <div class="filters">
            <el-select v-model="filter.category" placeholder="主题" clearable @change="loadData">
              <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
            </el-select>
            <el-select v-model="filter.risk" placeholder="风险倾向" clearable @change="loadData">
              <el-option label="低风险" value="positive" />
              <el-option label="高风险" value="negative" />
              <el-option label="需复核" value="neutral" />
            </el-select>
            <el-button @click="handleExport" type="success">导出 CSV</el-button>
            <el-button @click="loadData" :icon="'Refresh'">刷新</el-button>
          </div>
        </div>
      </template>

      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="title" label="标题" show-overflow-tooltip min-width="180" />
        <el-table-column prop="content" label="内容" show-overflow-tooltip min-width="250" />
        <el-table-column prop="category" label="主题" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ row.category }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sentiment" label="风险倾向" width="100">
          <template #default="{ row }">
            <el-tag :type="riskType(row.sentiment)" size="small">
              {{ riskLabel(row.sentiment) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="categoryConfidence" label="主题置信度" width="110">
          <template #default="{ row }">
            {{ percent(row.categoryConfidence) }}%
          </template>
        </el-table-column>
        <el-table-column prop="keywords" label="关键词" width="180" show-overflow-tooltip />
        <el-table-column prop="analyzedAt" label="研判时间" width="170">
          <template #default="{ row }">{{ formatTime(row.analyzedAt) }}</template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadData"
        @current-change="loadData"
      />
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { exportResults, getResults } from '../api'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const filter = ref({ category: '', risk: '' })
const categories = ['病害资讯', '防治建议', '田间巡检', '农业政策', '市场动态', '技术资料', '其他']

onMounted(() => loadData())

async function loadData() {
  loading.value = true
  try {
    const data = await getResults({
      page: page.value,
      size: size.value,
      category: filter.value.category || undefined,
      sentiment: filter.value.risk || undefined
    })
    list.value = data.list
    total.value = data.total
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

function riskType(value) {
  return { positive: 'success', negative: 'danger', neutral: 'warning' }[value] || 'info'
}

function riskLabel(value) {
  return { positive: '低风险', negative: '高风险', neutral: '需复核' }[value] || value
}

function percent(value) {
  return Math.round(Number(value || 0) * 1000) / 10
}

function formatTime(t) {
  return t ? String(t).replace('T', ' ').substring(0, 19) : ''
}

async function handleExport() {
  try {
    const blob = await exportResults({
      category: filter.value.category || undefined,
      sentiment: filter.value.risk || undefined
    })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'agri_text_records.csv'
    a.click()
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error(e.message || '导出失败')
  }
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.filters { display: flex; gap: 10px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
