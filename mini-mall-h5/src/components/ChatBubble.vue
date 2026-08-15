<template>
  <div class="chat-bubble">
    <!-- Floating button -->
    <div class="fab" @click="toggle" v-show="!open">
      <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
        <path d="M21 15a2 2 0 01-2 2H7l-4 4V5a2 2 0 012-2h14a2 2 0 012 2z"/>
      </svg>
    </div>

    <!-- Chat panel -->
    <transition name="slide-up">
      <div class="panel" v-if="open">
        <div class="header">
          <div class="header-left">
            <div class="avatar">小M</div>
            <div class="header-text">
              <div class="header-title">客服小M</div>
              <div class="header-sub">{{ connected ? '在线' : '连接中...' }}</div>
            </div>
          </div>
          <van-icon name="cross" size="20" @click="open = false" />
        </div>

        <div class="messages" ref="msgList">
          <div class="msg welcome">
            <div class="bubble">您好！我是客服小M 👋<br/>有什么可以帮您的？</div>
          </div>

          <div v-for="(pair, i) in pairs" :key="i" class="qa-card">
            <div class="qa q" v-if="pair.question !== null">
              <div class="bubble">{{ pair.question }}</div>
            </div>
            <div class="qa a" v-if="pair.answer !== null">
              <div class="bubble">{{ pair.answer }}</div>
            </div>
          </div>

          <div class="msg assistant typing" v-if="streaming">
            <div class="bubble">
              <span class="dot"></span><span class="dot"></span><span class="dot"></span>
            </div>
          </div>
        </div>

        <div class="input-bar">
          <van-field
            v-model="input"
            placeholder="输入问题..."
            :disabled="!connected"
            @keypress.enter="send"
            class="input"
          >
            <template #button>
              <van-button size="small" type="danger" round @click="send" :disabled="!connected || !input.trim()">发送</van-button>
            </template>
          </van-field>
        </div>

        <!-- Quick actions -->
        <div class="quick-actions">
          <span class="tag" @click="quickSend('有什么优惠活动？')">优惠活动</span>
          <span class="tag" @click="quickSend('推荐一些热卖商品')">热卖推荐</span>
          <span class="tag" @click="quickSend('帮我查一下订单')">查订单</span>
          <span class="tag" @click="quickSend('如何付款？')">支付方式</span>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, nextTick, computed, onMounted, onUnmounted } from 'vue'

const open = ref(false)
const input = ref('')
const messages = ref([])
const streaming = ref(false)
const connected = ref(false)
let ws = null
let streamBuffer = ''
let activeIdx = -1
const msgList = ref(null)

// Pair each user question with its following assistant answer (Q on top, A below).
// When no question precedes an answer (e.g. standalone), the answer shows alone.
const pairs = computed(() => {
  const result = []
  let cur = null
  for (const m of messages.value) {
    if (m.role === 'user') {
      cur = { question: m.content, answer: null }
      result.push(cur)
    } else if (cur) {
      cur.answer = m.content
    } else {
      result.push({ question: null, answer: m.content })
    }
  }
  return result
})

function toggle() {
  open.value = !open.value
  if (open.value && !ws) connect()
}

function connect() {
  const token = localStorage.getItem('token')
  if (!token) return

  const proto = location.protocol === 'https:' ? 'wss:' : 'ws:'
  const host = location.hostname === 'localhost' ? 'localhost:8080' : location.host
  ws = new WebSocket(`${proto}//${host}/ws/chat?token=${token}`)

  ws.onopen = () => {
    connected.value = true
    scrollBottom()
  }

  ws.onmessage = (e) => {
    try {
      const data = JSON.parse(e.data)
      if (data.type === 'chunk') {
        if (!streaming.value) {
          streaming.value = true
          streamBuffer = ''
          messages.value.push({ role: 'assistant', content: '' })
          activeIdx = messages.value.length - 1
        }
        streamBuffer += data.content
        messages.value[activeIdx].content = streamBuffer
        scrollBottom()
      } else if (data.type === 'done') {
        // End-of-stream: close the typing indicator and reset for the next round
        streaming.value = false
        activeIdx = -1
        scrollBottom()
      }
    } catch {}
  }

  ws.onerror = () => {
    connected.value = false; streaming.value = false; ws = null
  }
  ws.onclose = () => {
    connected.value = false; streaming.value = false; ws = null
  }
}

function send() {
  const text = input.value.trim()
  if (!text || !connected.value) return

  messages.value.push({ role: 'user', content: text })
  input.value = ''
  ws.send(text)
  scrollBottom()
}

function quickSend(text) {
  input.value = text
  send()
}

function scrollBottom() {
  nextTick(() => {
    if (msgList.value) {
      msgList.value.scrollTop = msgList.value.scrollHeight
    }
  })
}

onMounted(() => {
  // Pre-connect in background
  const token = localStorage.getItem('token')
  if (token) connect()
})

onUnmounted(() => {
  if (ws) ws.close()
})
</script>

<style scoped>
.chat-bubble {
  position: fixed;
  bottom: 70px;
  right: 14px;
  z-index: 9999;
}

/* FAB */
.fab {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: linear-gradient(135deg, #e53e3e, #c53030);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(229, 62, 62, 0.35);
  transition: transform 0.2s;
}
.fab:active { transform: scale(0.92); }

/* Panel */
.panel {
  position: fixed;
  bottom: 0;
  right: 0;
  width: 100%;
  max-width: 400px;
  height: 520px;
  background: #fff;
  border-radius: 16px 16px 0 0;
  display: flex;
  flex-direction: column;
  box-shadow: 0 -4px 30px rgba(0,0,0,0.12);
}

/* Header */
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  background: linear-gradient(135deg, #e53e3e, #c53030);
  border-radius: 16px 16px 0 0;
}
.header-left { display: flex; align-items: center; gap: 10px; }
.avatar {
  width: 38px; height: 38px; border-radius: 50%;
  background: rgba(255,255,255,0.2); color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 15px; font-weight: 700;
}
.header-title { color: #fff; font-size: 15px; font-weight: 600; }
.header-sub { color: rgba(255,255,255,0.75); font-size: 11px; margin-top: 1px; }

/* Messages */
.messages {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  background: #f7f7f7;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.msg { display: flex; }

/* Paired Q→A card: question on top, answer below */
.qa-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  background: #fff;
  border-radius: 12px;
  padding: 8px 10px;
  box-shadow: 0 1px 4px rgba(0,0,0,0.05);
}
.qa { display: flex; }
.qa.q { justify-content: flex-end; }
.qa.a { justify-content: flex-start; }

.bubble {
  max-width: 88%;
  padding: 9px 13px;
  border-radius: 12px;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}
.qa.q .bubble {
  background: var(--brand, #e53e3e);
  color: #fff;
  border-bottom-right-radius: 4px;
}
.qa.a .bubble {
  background: #f7f7f7;
  color: #333;
  border-bottom-left-radius: 4px;
}
.msg.welcome .bubble {
  background: #fff;
  color: #666;
  font-size: 13px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.06);
}

/* Typing dots */
.dot {
  display: inline-block;
  width: 6px; height: 6px; border-radius: 50%;
  background: #bbb;
  margin: 0 2px;
  animation: blink 1.4s infinite;
}
.dot:nth-child(2) { animation-delay: 0.2s; }
.dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes blink {
  0%, 60%, 100% { opacity: 0.3; }
  30% { opacity: 1; }
}

/* Input */
.input-bar {
  border-top: 1px solid #f0f0f0;
  padding: 6px 8px;
}
.input :deep(.van-field__control) { font-size: 13px; }

/* Quick actions */
.quick-actions {
  display: flex;
  gap: 8px;
  padding: 6px 12px 12px;
  flex-wrap: wrap;
  border-top: 1px solid #f5f5f5;
}
.tag {
  background: #fff5f5;
  color: #e53e3e;
  border: 1px solid #fed7d7;
  padding: 5px 12px;
  border-radius: 20px;
  font-size: 11px;
  cursor: pointer;
  transition: all 0.15s;
}
.tag:active { background: #fed7d7; }

/* Transitions */
.slide-up-enter-active, .slide-up-leave-active {
  transition: all 0.3s ease;
}
.slide-up-enter-from, .slide-up-leave-to {
  transform: translateY(100%);
  opacity: 0;
}
</style>
