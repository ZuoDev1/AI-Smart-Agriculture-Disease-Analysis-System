<template>
  <div class="chat-page">
    <el-card shadow="hover" class="chat-card">
      <template #header>
        <div class="card-header">
          <div class="title-wrap">
            <img class="title-logo" src="/logo/logo_ai.jpg" alt="AI 助手 Logo" />
            <span>农业病害 AI 助手</span>
          </div>
          <div class="header-actions">
            <el-tag v-if="llmConfig.enabled" type="success" size="small">{{ llmConfig.model }}</el-tag>
            <el-tag v-else type="warning" size="small">未配置大模型</el-tag>
            <el-button size="small" @click="clearChat" :disabled="!messages.length">清空对话</el-button>
          </div>
        </div>
      </template>

      <el-alert
        v-if="!llmConfig.enabled"
        title="大模型未启用，请检查 application.yml 中的 llm 配置"
        type="warning"
        show-icon
        :closable="false"
        style="margin-bottom: 12px"
      />

      <div ref="messageListRef" class="message-list">
        <div v-if="!messages.length" class="welcome">
          <img class="welcome-logo" src="/logo/logo_ai.jpg" alt="农业病害 AI 助手 Logo" />
          <h3>你好，我是农业病害助手</h3>
          <p>可以围绕病害识别结果、症状判断、田间防治、低置信度复核和系统使用进行问答。</p>
          <div class="quick-prompts">
            <el-button v-for="p in quickPrompts" :key="p" round @click="usePrompt(p)">
              {{ p }}
            </el-button>
          </div>
        </div>

        <div class="messages-inner">
          <div
            v-for="(msg, idx) in messages"
            :key="idx"
            class="message-row"
            :class="msg.role"
          >
            <div class="avatar">
              <el-icon v-if="msg.role === 'user'"><User /></el-icon>
              <img v-else src="/logo/logo_ai.jpg" alt="AI 助手" />
            </div>
            <div class="bubble">
              <div class="bubble-role">{{ msg.role === 'user' ? '我' : 'AI 助手' }}</div>
              <div
                v-if="msg.role === 'assistant'"
                class="bubble-content markdown-body"
                v-html="renderMarkdown(msg.content)"
              />
              <div v-else class="bubble-content">{{ msg.content }}</div>
            </div>
          </div>
          <div v-if="loading" class="message-row assistant">
            <div class="avatar"><img src="/logo/logo_ai.jpg" alt="AI 助手" /></div>
            <div class="bubble">
              <div class="bubble-role">AI 助手</div>
              <div class="bubble-content typing">
                <span class="dot"></span><span class="dot"></span><span class="dot"></span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="input-area">
        <el-input
          v-model="input"
          type="textarea"
          :rows="3"
          resize="none"
          placeholder="输入你的问题，Enter 发送，Shift+Enter 换行"
          :disabled="loading"
          @keydown.enter.exact.prevent="send"
        />
        <div class="input-actions">
          <span class="hint">系统会结合当前识别记录和病害统计进行回答</span>
          <el-button type="primary" :loading="loading" :disabled="!input.trim()" @click="send">
            发送
          </el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getLlmConfig, sendChatMessage } from '../api'
import { renderMarkdown } from '../utils/markdown'

const messages = ref([])
const input = ref('')
const loading = ref(false)
const llmConfig = ref({ enabled: false, model: '' })
const messageListRef = ref(null)

const quickPrompts = [
  '葡萄黑腐病应该怎么防治？',
  '低置信度识别结果应该怎么处理？',
  '帮我解读一下病害预警的含义',
  '这个系统的病灶热力图怎么看？'
]

onMounted(async () => {
  try {
    llmConfig.value = await getLlmConfig()
  } catch (e) {
    // ignore
  }
})

function usePrompt(text) {
  input.value = text
  send()
}

async function send() {
  const text = input.value.trim()
  if (!text || loading.value) return
  if (!llmConfig.value.enabled) {
    ElMessage.warning('请先配置并启用大模型 API')
    return
  }

  messages.value.push({ role: 'user', content: text })
  input.value = ''
  loading.value = true
  await scrollToBottom()

  try {
    const data = await sendChatMessage(messages.value)
    messages.value.push({ role: 'assistant', content: data.content })
  } catch (e) {
    messages.value.pop()
    input.value = text
    ElMessage.error(e.message)
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}

function clearChat() {
  messages.value = []
  input.value = ''
}

async function scrollToBottom() {
  await nextTick()
  const el = messageListRef.value
  if (el) el.scrollTop = el.scrollHeight
}
</script>

<style scoped>
.chat-page { max-width: 980px; margin: 0 auto; }
.chat-card :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 170px);
  min-height: 560px;
  padding: 0 20px 20px;
}
.card-header { display: flex; justify-content: space-between; align-items: center; }
.title-wrap { display: flex; align-items: center; gap: 10px; font-size: 16px; font-weight: 700; }
.title-logo { width: 28px; height: 28px; border-radius: 7px; object-fit: cover; }
.header-actions { display: flex; align-items: center; gap: 8px; }
.message-list { flex: 1; overflow-y: auto; padding: 16px 0; margin-bottom: 8px; }
.messages-inner { max-width: 820px; margin: 0 auto; }
.welcome {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  min-height: 360px; color: #475569; text-align: center;
}
.welcome-logo {
  width: 78px;
  height: 78px;
  border-radius: 18px;
  object-fit: cover;
  box-shadow: 0 16px 38px rgba(22, 101, 52, 0.20);
}
.welcome h3 { margin: 16px 0 8px; color: #0f172a; font-size: 20px; }
.welcome p { font-size: 14px; color: #64748b; }
.quick-prompts { display: flex; flex-wrap: wrap; gap: 10px; justify-content: center; margin-top: 28px; max-width: 700px; }
.message-row { display: flex; gap: 12px; margin-bottom: 20px; }
.message-row.user { flex-direction: row-reverse; }
.avatar {
  width: 40px; height: 40px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; color: #fff; font-size: 18px;
  overflow: hidden;
}
.avatar img { width: 100%; height: 100%; object-fit: cover; }
.message-row.user .avatar { background: linear-gradient(135deg, #166534, #22c55e); }
.message-row.assistant .avatar { background: #ecfdf5; border: 1px solid #bbf7d0; }
.bubble {
  max-width: 72%;
  padding: 12px 16px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.04);
}
.message-row.user .bubble { background: #eff6f2; border-color: #cce7d3; }
.bubble-role { font-size: 12px; color: #64748b; margin-bottom: 6px; }
.bubble-content { white-space: pre-wrap; line-height: 1.75; font-size: 14px; color: #1f2937; word-break: break-word; }
.markdown-body { white-space: normal; }
.markdown-body :deep(h1), .markdown-body :deep(h2), .markdown-body :deep(h3) { margin: 8px 0; font-size: 16px; }
.markdown-body :deep(ul) { padding-left: 20px; margin: 6px 0; }
.markdown-body :deep(code) { background: #eef2f7; padding: 2px 5px; border-radius: 4px; }
.typing { display: flex; gap: 5px; align-items: center; height: 20px; }
.dot { width: 7px; height: 7px; border-radius: 50%; background: #16a34a; animation: blink 1.2s infinite; }
.dot:nth-child(2) { animation-delay: 0.2s; }
.dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes blink {
  0%, 80%, 100% { opacity: 0.3; transform: scale(0.85); }
  40% { opacity: 1; transform: scale(1); }
}
.input-area { border-top: 1px solid #dbe7df; padding-top: 16px; max-width: 820px; margin: 0 auto; width: 100%; }
.input-actions { display: flex; justify-content: space-between; align-items: center; margin-top: 10px; }
.hint { font-size: 12px; color: #94a3b8; }
</style>
