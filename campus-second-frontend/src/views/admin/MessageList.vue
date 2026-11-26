<template>
  <div class="message-list">
    <el-card shadow="never">
      <template #header>
        <div class="message-list__header">
          <span>消息管理</span>
        </div>
      </template>

      <div class="message-list__body">
        <div class="message-list__conv">
          <div v-loading="convLoading" class="message-list__conv-list">
            <template v-if="conversations.length">
              <div
                v-for="c in conversations"
                :key="c.id"
                class="conv-item"
                :class="{ 'is-active': c.id === activeId }"
                @click="selectConversation(c)"
              >
                <div class="conv-item__top">
                  <el-avatar :size="36" :src="c.peerAvatar || defaultAvatar" />
                  <div class="conv-item__info">
                    <span class="conv-item__name">{{ c.peerUsername || '买家' }}</span>
                    <span class="conv-item__product">{{ c.productName || '—' }}</span>
                  </div>
                  <el-tooltip content="删除会话" placement="top">
                    <el-icon class="conv-item__del" @click.stop="handleDelete(c)"><Delete /></el-icon>
                  </el-tooltip>
                  <span class="conv-item__time">{{ formatTime(c.lastTime) }}</span>
                </div>
                <div class="conv-item__preview">{{ c.lastMessage || '暂无消息' }}</div>
              </div>
            </template>
            <el-empty v-else-if="!convLoading" description="暂无买家咨询" :image-size="80" />
          </div>
        </div>

        <div class="message-list__window">
          <template v-if="activeConversation">
            <div class="chat-window__header">
              <el-avatar :size="32" :src="activeConversation.peerAvatar || defaultAvatar" />
              <div class="chat-window__header-info">
                <span class="chat-window__header-name">{{ activeConversation.peerUsername || '买家' }}</span>
                  <span class="chat-window__header-product">
                  <img v-if="activeConversation.productImage" :src="activeConversation.productImage" class="chat-window__header-img" />
                  {{ activeConversation.productName || '—' }}
                </span>
              </div>
            </div>
            <div ref="msgListRef" class="chat-window__messages">
              <div
                v-for="m in messages"
                :key="m.id"
                class="msg-item"
                :class="{ 'is-mine': m.senderId === myId }"
              >
                <div class="msg-item__bubble">{{ m.content }}</div>
                <div class="msg-item__time">{{ formatTime(m.createdAt) }}</div>
              </div>
              <el-empty v-if="!messages.length" description="买家还没发消息" :image-size="60" />
            </div>
            <div class="chat-window__input">
              <el-input
                v-model="inputText"
                type="textarea"
                :rows="2"
                maxlength="500"
                placeholder="回复买家"
                @keydown.enter.exact.prevent="handleSend"
              />
              <el-button type="primary" :loading="sending" @click="handleSend">发送</el-button>
            </div>
          </template>
          <el-empty v-else description="选择左侧会话回复买家" />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete } from '@element-plus/icons-vue'
import { listConversations, listMessages, sendMessage, deleteConversation } from '@/api/message'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const conversations = ref([])
const convLoading = ref(false)
const activeId = ref(null)
const messages = ref([])
const inputText = ref('')
const sending = ref(false)
const msgListRef = ref(null)

let pollTimer = null

const defaultAvatar = '/default-avatar.svg'

const myId = computed(() => userStore.user?.id)
const activeConversation = computed(() =>
  conversations.value.find(c => c.id === activeId.value)
)

function formatTime(time) {
  if (!time) return ''
  return String(time).replace('T', ' ').slice(0, 16)
}

async function fetchConversations() {
  convLoading.value = true
  try {
    conversations.value = await listConversations()
    if (!activeId.value && conversations.value.length) {
      activeId.value = conversations.value[0].id
    }
    if (activeId.value) {
      await fetchMessages(activeId.value)
    }
  } finally {
    convLoading.value = false
  }
}

async function fetchMessages(conversationId) {
  messages.value = await listMessages(conversationId)
  scrollToBottom()
  // 标记已读后立刻刷新顶栏红点，红点不再要等切走页面才消失
  userStore.refreshChatUnread()
}

async function selectConversation(c) {
  activeId.value = c.id
  await fetchMessages(c.id)
}

// 删除会话：删掉后聊天记录一起清掉，正在看的会话被删就回到未选中状态
async function handleDelete(c) {
  try {
    await ElMessageBox.confirm('删除后这个会话和里面的聊天记录都会清掉，确定删除吗？', '删除会话', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await deleteConversation(c.id)
  ElMessage.success('会话已删除')
  conversations.value = conversations.value.filter(item => item.id !== c.id)
  if (activeId.value === c.id) {
    activeId.value = null
    messages.value = []
    if (conversations.value.length) {
      await selectConversation(conversations.value[0])
    }
  }
}

async function handleSend() {
  const text = inputText.value.trim()
  if (!text || !activeId.value) return
  sending.value = true
  try {
    await sendMessage(activeId.value, text)
    inputText.value = ''
    await fetchMessages(activeId.value)
  } finally {
    sending.value = false
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (msgListRef.value) {
      msgListRef.value.scrollTop = msgListRef.value.scrollHeight
    }
  })
}

function startPolling() {
  pollTimer = setInterval(fetchConversations, 3000)
}

onMounted(async () => {
  await fetchConversations()
  startPolling()
})

onBeforeUnmount(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.message-list__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.message-list__body {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: var(--spacing-4);
  height: calc(100vh - 220px);
  min-height: 400px;
}
.message-list__conv {
  border: var(--border-light);
  border-radius: var(--radius-base);
  overflow: hidden;
}
.message-list__conv-list {
  height: 100%;
  overflow-y: auto;
}
.conv-item {
  padding: var(--spacing-3) var(--spacing-4);
  cursor: pointer;
  border-bottom: var(--border-light);
  transition: background var(--duration-normal);
}
.conv-item:hover {
  background: var(--color-bg-body);
}
.conv-item.is-active {
  background: #e8f3ff;
}
.conv-item__top {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: var(--spacing-1);
}
.conv-item__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.conv-item__name {
  font-weight: var(--font-weight-medium);
  font-size: var(--font-size-sm);
  color: var(--color-text-primary);
}
.conv-item__product {
  font-size: 12px;
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.conv-item__time {
  font-size: 12px;
  color: var(--color-text-secondary);
  flex-shrink: 0;
}
/* 删除会话的小图标：平时半透明，悬停会话时显出来 */
.conv-item__del {
  flex-shrink: 0;
  color: var(--color-text-secondary);
  opacity: 0.35;
  cursor: pointer;
  transition: opacity var(--duration-fast), color var(--duration-fast);
}
.conv-item:hover .conv-item__del,
.conv-item__del:hover {
  opacity: 1;
}
.conv-item__del:hover {
  color: var(--color-danger, #f56c6c);
}
.conv-item__preview {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.message-list__window {
  border: var(--border-light);
  border-radius: var(--radius-base);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.chat-window__header {
  padding: var(--spacing-4);
  font-weight: var(--font-weight-semibold);
  border-bottom: var(--border-light);
  display: flex;
  align-items: center;
  gap: 10px;
}
.chat-window__header-info {
  display: flex;
  flex-direction: column;
}
.chat-window__header-name {
  font-size: var(--font-size-md);
  color: var(--color-text-primary);
}
.chat-window__header-product {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: var(--font-weight-normal);
  color: var(--color-text-secondary);
}
.chat-window__header-img {
  width: 20px;
  height: 20px;
  border-radius: 4px;
  object-fit: cover;
}
.chat-window__messages {
  flex: 1;
  overflow-y: auto;
  padding: var(--spacing-4);
  background: var(--color-bg-body);
}
.msg-item {
  display: flex;
  flex-direction: column;
  margin-bottom: var(--spacing-3);
  align-items: flex-start;
}
.msg-item.is-mine {
  align-items: flex-end;
}
.msg-item__bubble {
  max-width: 70%;
  padding: var(--spacing-3) var(--spacing-4);
  border-radius: var(--radius-base);
  background: var(--color-white);
  box-shadow: var(--shadow-base);
  word-break: break-word;
}
.msg-item.is-mine .msg-item__bubble {
  background: #409eff;
  color: #fff;
}
.msg-item__time {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-top: 4px;
}
.chat-window__input {
  display: flex;
  gap: var(--spacing-3);
  padding: var(--spacing-4);
  border-top: var(--border-light);
  align-items: flex-end;
}
.chat-window__input .el-textarea {
  flex: 1;
}
</style>
