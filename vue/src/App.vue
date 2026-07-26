<template>
  <el-container class="app-container" v-if="!isLogin">
    <el-aside width="232px" class="sidebar">
      <div class="logo">
        <img class="brand-logo" src="/logo/logo.png" alt="智慧农业病害系统 Logo" />
        <div>
          <span class="brand-title">智慧农业病害系统</span>
          <small>AI Disease Console</small>
        </div>
      </div>

      <el-menu
        :default-active="route.path"
        router
        class="nav-menu"
        background-color="transparent"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
      >
        <el-menu-item index="/dashboard">
          <el-icon><Odometer /></el-icon><span>数据总览</span>
        </el-menu-item>
        <el-menu-item index="/disease">
          <el-icon><Picture /></el-icon><span>病害识别</span>
        </el-menu-item>
        <el-menu-item index="/model">
          <el-icon><TrendCharts /></el-icon><span>模型实验</span>
        </el-menu-item>
        <el-menu-item index="/alerts">
          <el-icon><Bell /></el-icon><span>病害预警</span>
        </el-menu-item>
        <el-menu-item index="/report">
          <el-icon><ChatDotRound /></el-icon><span>智能解读</span>
        </el-menu-item>
        <el-menu-item index="/chat">
          <el-icon><ChatLineRound /></el-icon><span>AI 助手</span>
        </el-menu-item>
        <el-menu-item index="/collection">
          <el-icon><Download /></el-icon><span>农业资讯采集</span>
        </el-menu-item>
        <el-menu-item index="/analysis">
          <el-icon><Edit /></el-icon><span>农业文本研判</span>
        </el-menu-item>
        <el-menu-item index="/batch">
          <el-icon><Upload /></el-icon><span>批量文本研判</span>
        </el-menu-item>
        <el-menu-item index="/results">
          <el-icon><Document /></el-icon><span>研判记录</span>
        </el-menu-item>
        <el-menu-item index="/monitor">
          <el-icon><Monitor /></el-icon><span>系统监控</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <img src="/logo/logo_ai.jpg" alt="AI Logo" />
        <div>
          <strong>蒸馏学生模型</strong>
          <span>PlantDoc 泛化评估 66.81%</span>
        </div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div>
          <h2>{{ currentTitle }}</h2>
          <p>真实场景叶片病害识别、预警与智能解读</p>
        </div>
        <div class="header-right">
          <span class="user-info">{{ displayName }}</span>
          <el-button type="danger" link @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
  <router-view v-else />
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const currentTitle = computed(() => route.meta.title || '首页')
const isLogin = computed(() => route.path === '/login')
const userInfo = ref(JSON.parse(localStorage.getItem('user') || '{}'))
const displayName = computed(() => sanitizeName(userInfo.value.nickname, userInfo.value.username))

function handleLogout() {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  router.push('/login')
}

function sanitizeName(nickname, fallback) {
  const safeFallback = fallback === 'admin' ? '系统管理员' : (fallback || '系统管理员')
  if (!nickname || typeof nickname !== 'string' || !nickname.trim()) return safeFallback
  if (/^[\p{Script=Han}A-Za-z0-9_\-\s]+$/u.test(nickname)) return nickname
  return safeFallback
}
</script>

<style>
:root {
  --agri-bg: #f3f7f1;
  --agri-sidebar: #0b2f25;
  --agri-sidebar-2: #114437;
  --agri-primary: #1f7a4d;
  --agri-primary-soft: #dcfce7;
  --agri-accent: #22c55e;
  --agri-gold: #d99a20;
  --agri-sky: #1d7fa6;
  --agri-ink: #0f172a;
  --agri-muted: #64748b;
  --agri-border: #d8e7dc;
  --agri-surface: #ffffff;
  --agri-danger: #dc2626;
  --el-color-primary: #1f7a4d;
  --el-color-success: #16a34a;
  --el-color-warning: #d97706;
  --el-color-danger: #dc2626;
  --el-border-radius-base: 6px;
  --el-border-radius-small: 4px;
}

* { margin: 0; padding: 0; box-sizing: border-box; }
html { background: var(--agri-bg); }
body {
  font-family: "Inter", "Microsoft YaHei", "PingFang SC", Arial, sans-serif;
  background:
    linear-gradient(180deg, #fbfdf8 0%, #f1f7ef 42%, #eaf3ee 100%);
  color: var(--agri-ink);
}

.app-container { height: 100vh; }
.sidebar {
  display: flex;
  flex-direction: column;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.05) 0%, transparent 34%),
    linear-gradient(180deg, var(--agri-sidebar) 0%, var(--agri-sidebar-2) 100%);
  box-shadow: 12px 0 32px rgba(15, 23, 42, 0.20);
}
.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 16px;
  color: #fff;
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
}
.brand-logo {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  object-fit: cover;
  border: 1px solid rgba(255, 255, 255, 0.24);
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.22);
}
.brand-title {
  display: block;
  font-size: 15px;
  font-weight: 700;
  line-height: 1.3;
}
.logo small {
  display: block;
  margin-top: 2px;
  color: #9de7b9;
  font-size: 11px;
}
.nav-menu {
  flex: 1;
  border-right: none;
  padding: 10px 10px 0;
}
.nav-menu .el-menu-item {
  height: 44px;
  margin: 4px 0;
  border-radius: 7px;
  transition: background-color 180ms ease, transform 180ms ease, color 180ms ease;
}
.nav-menu .el-menu-item:hover {
  background: rgba(255, 255, 255, 0.08);
  transform: translateX(2px);
}
.nav-menu .el-menu-item.is-active {
  background: linear-gradient(90deg, rgba(31, 122, 77, 0.98), rgba(217, 154, 32, 0.86));
  box-shadow: inset 3px 0 0 #fef3c7, 0 8px 18px rgba(2, 44, 34, 0.24);
}
.sidebar-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 12px;
  padding: 12px;
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.10);
  border: 1px solid rgba(255, 255, 255, 0.08);
  color: #e2e8f0;
}
.sidebar-footer img {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  object-fit: cover;
}
.sidebar-footer strong,
.sidebar-footer span {
  display: block;
}
.sidebar-footer strong { font-size: 12px; }
.sidebar-footer span { margin-top: 2px; font-size: 11px; color: #b6c7bc; }
.header {
  height: 72px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(12px);
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid rgba(31, 122, 77, 0.12);
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.05);
  padding: 0 24px;
}
.header h2 { font-size: 20px; color: var(--agri-ink); line-height: 1.3; }
.header p { margin-top: 3px; color: var(--agri-muted); font-size: 12px; }
.header-right { display: flex; align-items: center; gap: 12px; }
.user-info { color: #334155; font-size: 14px; }
.main-content {
  padding: 20px;
  overflow-y: auto;
  background:
    linear-gradient(90deg, rgba(31, 122, 77, 0.05) 0 1px, transparent 1px),
    linear-gradient(180deg, rgba(31, 122, 77, 0.04) 0 1px, transparent 1px);
  background-size: 28px 28px;
}

.el-card {
  border: 1px solid var(--agri-border);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 12px 30px rgba(24, 64, 45, 0.07);
  transition: box-shadow 180ms ease, transform 180ms ease, border-color 180ms ease;
}
.el-card:hover {
  border-color: #b6d9c0;
  box-shadow: 0 16px 38px rgba(24, 64, 45, 0.11);
}
.el-card__header {
  padding: 15px 20px;
  font-weight: 700;
  color: #1f2937;
  background: linear-gradient(180deg, #ffffff 0%, #f6fbf7 100%);
}
.el-button {
  transition: transform 160ms ease, box-shadow 160ms ease, background-color 160ms ease;
}
.el-button:not(.is-disabled):hover {
  transform: translateY(-1px);
}
.el-table tr {
  transition: background-color 160ms ease;
}

@media (prefers-reduced-motion: reduce) {
  *, *::before, *::after {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    scroll-behavior: auto !important;
    transition-duration: 0.01ms !important;
  }
}
</style>
