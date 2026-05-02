// 聊天页面
// 提供与 AI 多轮对话的界面，支持流式接收消息
import React, { useState, useRef, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate } from 'react-router-dom';

// 消息接口定义
interface Message {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  timestamp: number;
}

// 后端 API 基础 URL（使用相对路径，通过Vite代理转发到后端）
const API_BASE_URL = '';

const ChatPage: React.FC = () => {
  const [messages, setMessages] = useState<Message[]>([]);
  const [input, setInput] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  const messagesEndRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  // 自动滚动到底部
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  // 页面加载时聚焦输入框
  useEffect(() => {
    inputRef.current?.focus();
  }, []);

  /**
   * 处理发送消息
   * @param e 表单提交事件
   */
  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!input.trim() || isLoading) return;

    const userMessage = input.trim();
    setInput('');
    setError('');
    setIsLoading(true);

    // 添加用户消息到列表
    const userMsg: Message = {
      id: Date.now().toString(),
      role: 'user',
      content: userMessage,
      timestamp: Date.now(),
    };
    setMessages((prev) => [...prev, userMsg]);

    // 创建一个空的 AI 消息占位符
    const aiMsgId = (Date.now() + 1).toString();
    setMessages((prev) => [
      ...prev,
      { id: aiMsgId, role: 'assistant', content: '', timestamp: Date.now() },
    ]);

    try {
      await streamChat(userMessage, aiMsgId);
    } catch (err) {
      setError(err instanceof Error ? err.message : '发送消息失败');
      // 移除失败的 AI 消息
      setMessages((prev) => prev.filter((m) => m.id !== aiMsgId));
    } finally {
      setIsLoading(false);
      inputRef.current?.focus();
    }
  };

  /**
   * 流式接收聊天消息
   * 使用 EventSource 接收 SSE 格式的流式响应
   * @param userMessage 用户发送的消息
   * @param aiMsgId AI 消息的 ID
   */
  const streamChat = (userMessage: string, aiMsgId: string): Promise<void> => {
    return new Promise((resolve, reject) => {
      const xhr = new XMLHttpRequest();
      xhr.open('POST', `${API_BASE_URL}/chat/stream`, true);
      xhr.setRequestHeader('Content-Type', 'text/plain');
      xhr.setRequestHeader('Authorization', `Bearer ${user?.token}`);

      let aiContent = '';
      let buffer = '';

      xhr.onprogress = () => {
        // 获取新增的响应文本
        const newText = xhr.responseText.slice(buffer.length);
        buffer = xhr.responseText;

        // 解析 SSE 格式的数据
        const lines = newText.split('\n');
        for (const line of lines) {
          if (line.startsWith('data:')) {
            const data = line.slice(5).trim();
            if (data && data !== '[DONE]') {
              aiContent += data;
              setMessages((prev) =>
                prev.map((msg) =>
                  msg.id === aiMsgId ? { ...msg, content: aiContent } : msg
                )
              );
            }
          }
        }
      };

      xhr.onload = () => {
        if (xhr.status >= 200 && xhr.status < 300) {
          resolve();
        } else {
          reject(new Error(`请求失败: ${xhr.status}`));
        }
      };

      xhr.onerror = () => {
        reject(new Error('网络错误'));
      };

      xhr.send(userMessage);
    });
  };

  /**
   * 处理清除对话历史
   */
  const handleClear = async () => {
    try {
      const response = await fetch(`${API_BASE_URL}/chat/clear`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${user?.token}`,
        },
      });

      if (response.ok) {
        setMessages([]);
      }
    } catch (err) {
      console.error('清除历史失败:', err);
    }
  };

  /**
   * 处理登出
   */
  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="chat-container">
      {/* 头部 */}
      <header className="chat-header">
        <h2>AI 助手</h2>
        <div className="header-actions">
          <span className="user-info">{user?.nickname || user?.username}</span>
          <button onClick={handleClear} className="btn-secondary" disabled={messages.length === 0}>
            清除历史
          </button>
          <button onClick={handleLogout} className="btn-secondary">
            退出登录
          </button>
        </div>
      </header>

      {/* 消息列表 */}
      <div className="messages-container">
        {messages.length === 0 && (
          <div className="welcome-message">
            <h3>你好，{user?.nickname || user?.username}！</h3>
            <p>我是 AI 助手，有什么可以帮助你的吗？</p>
          </div>
        )}

        {messages.map((msg) => (
          <div key={msg.id} className={`message ${msg.role}`}>
            <div className="message-avatar">
              {msg.role === 'user' ? '👤' : '🤖'}
            </div>
            <div className="message-content">
              <pre>{msg.content || (msg.role === 'assistant' && isLoading ? '思考中...' : '')}</pre>
            </div>
          </div>
        ))}
        <div ref={messagesEndRef} />
      </div>

      {/* 错误提示 */}
      {error && <div className="error-message">{error}</div>}

      {/* 输入框 */}
      <form onSubmit={handleSend} className="chat-input-form">
        <input
          ref={inputRef}
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="输入消息..."
          disabled={isLoading}
          className="chat-input"
        />
        <button type="submit" disabled={isLoading || !input.trim()} className="btn-primary">
          {isLoading ? '发送中...' : '发送'}
        </button>
      </form>
    </div>
  );
};

export default ChatPage;
