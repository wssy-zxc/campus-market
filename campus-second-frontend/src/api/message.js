import request from './request'

// 买家针对某件商品发起/获取会话
export function openConversation(productId) {
  return request.post('/conversations', null, { params: { productId } })
}

// 当前用户的会话列表
export function listConversations() {
  return request.get('/conversations')
}

// 会话内的消息列表
export function listMessages(conversationId) {
  return request.get(`/conversations/${conversationId}/messages`)
}

// 发送消息
export function sendMessage(conversationId, content) {
  return request.post(`/conversations/${conversationId}/messages`, { content })
}

// 删除会话（连同里面的消息）
export function deleteConversation(conversationId) {
  return request.delete(`/conversations/${conversationId}`)
}

// 未读私聊消息总数（导航红点用）
export function getChatUnreadCount() {
  return request.get('/conversations/unread-count')
}
