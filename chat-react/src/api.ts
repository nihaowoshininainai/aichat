// API 请求工具
// 封装与后端交互的请求方法

import type { Conversation } from './types';

// 使用相对路径，通过Vite代理转发到后端
const API_URL = '/api';

// 获取 token（从 localStorage 的 user 对象中读取）
function getToken(): string | null {
  const storedUser = localStorage.getItem('user');
  if (storedUser) {
    const user = JSON.parse(storedUser);
    return user?.token || null;
  }
  return null;
}

// 获取认证头
function getAuthHeaders(): HeadersInit {
  const token = getToken();
  return {
    'Content-Type': 'application/json',
    'Authorization': token ? `Bearer ${token}` : '',
  };
}

// 注册
export async function register(username: string, password: string): Promise<boolean> {
  const res = await fetch(`${API_URL}/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  });
  return res.ok;
}

// 登录
export async function login(username: string, password: string): Promise<string | null> {
  const res = await fetch(`${API_URL}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  });
  if (!res.ok) return null;
  const data = await res.json();
  return data.token;
}

// 获取会话列表
export async function getConversations(): Promise<Conversation[]> {
  const res = await fetch(`${API_URL}/conversations`, {
    headers: getAuthHeaders(),
  });
  if (!res.ok) return [];
  return res.json();
}

// 创建新会话
export async function createConversation(title?: string): Promise<Conversation | null> {
  const res = await fetch(`${API_URL}/conversations`, {
    method: 'POST',
    headers: getAuthHeaders(),
    body: JSON.stringify({ title: title || '新对话' }),
  });
  if (!res.ok) return null;
  return res.json();
}

// 删除会话
export async function deleteConversation(id: number): Promise<boolean> {
  const res = await fetch(`${API_URL}/conversations/${id}`, {
    method: 'DELETE',
    headers: getAuthHeaders(),
  });
  return res.ok;
}

// 重命名会话
export async function renameConversation(id: number, title: string): Promise<Conversation | null> {
  const res = await fetch(`${API_URL}/conversations/${id}`, {
    method: 'PUT',
    headers: getAuthHeaders(),
    body: JSON.stringify({ title }),
  });
  if (!res.ok) return null;
  return res.json();
}

// 消息类型
export interface ChatMessage {
  id: number;
  role: string;
  content: string;
  messageIndex: number;
  createdAt: number;
}

// 发送聊天消息（流式）
export async function sendChatMessage(
  conversationId: number,
  message: string,
  onToken: (token: string) => void
): Promise<void> {
  const token = getToken();

  try {
    const res = await fetch(`${API_URL}/chat/stream/${conversationId}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'text/plain',
        'Authorization': token ? `Bearer ${token}` : '',
      },
      body: message,
    });

    if (!res.ok) {
      const errorData = await res.json().catch(() => null);
      const errorMsg = errorData?.message || errorData?.error || `请求失败: ${res.status}`;
      throw new Error(errorMsg);
    }

    const reader = res.body?.getReader();
    if (!reader) throw new Error('无法读取响应流');

    const decoder = new TextDecoder();
    let buffer = '';

    while (true) {
      const { done, value } = await reader.read();
      if (done) break;

      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split('\n');
      buffer = lines.pop() || '';

      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.slice(5).trim();
          if (data === '[DONE]') continue;
          if (data) {
            onToken(data);
          }
        } else if (line.startsWith('event:error')) {
          const errorLine = lines[lines.indexOf(line) + 1];
          if (errorLine?.startsWith('data:')) {
            const errorData = JSON.parse(errorLine.slice(5).trim());
            throw new Error(errorData.message || 'AI 服务响应出错');
          }
        }
      }
    }
  } catch (err) {
    if (err instanceof TypeError) {
      throw new Error('网络连接失败，请检查后端服务是否正常运行');
    }
    throw err;
  }
}

// 获取会话历史消息
export async function getHistory(conversationId: number): Promise<ChatMessage[]> {
  const res = await fetch(`${API_URL}/chat/history/${conversationId}`, {
    headers: getAuthHeaders(),
  });
  if (!res.ok) return [];
  return res.json();
}
