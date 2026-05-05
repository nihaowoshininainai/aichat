// 聊天页面组件
// 实现聊天界面，支持流式消息接收和显示
import React, { useState, useRef, useEffect } from 'react';
import { Sidebar } from '../components/Sidebar';
import * as api from '../api';
import type { Message } from '../types';

export const ChatPage: React.FC = () => {
  const [messages, setMessages] = useState<Message[]>([]);
  const [input, setInput] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [activeConversationId, setActiveConversationId] = useState<number | null>(null);
  const [isLoadingHistory, setIsLoadingHistory] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  // 切换会话时加载历史记录
  useEffect(() => {
    if (!activeConversationId) {
      setMessages([]);
      return;
    }
    
    // 加载历史消息
    const loadHistory = async () => {
      setIsLoadingHistory(true);
      setMessages([]);
      try {
        const historyMessages = await api.getHistory(activeConversationId);
        const formattedMessages: Message[] = historyMessages.map((msg) => ({
          id: String(msg.id),
          role: msg.role === 'user' ? 'user' : 'assistant',
          content: msg.content,
          timestamp: new Date(msg.createdAt),
        }));
        setMessages(formattedMessages);
      } catch (err) {
        console.error('加载历史消息失败:', err);
      } finally {
        setIsLoadingHistory(false);
      }
    };
    
    loadHistory();
  }, [activeConversationId]);

  // 自动滚动到底部
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  // 切换会话
  const handleSelectConversation = (id: number) => {
    setActiveConversationId(id);
  };

  // 发送消息
  const handleSend = async () => {
    if (!input.trim() || !activeConversationId) return;

    const userMessage: Message = {
      id: Date.now().toString(),
      role: 'user',
      content: input.trim(),
      timestamp: new Date(),
    };

    setMessages((prev) => [...prev, userMessage]);
    setInput('');
    setIsLoading(true);

    // 创建 AI 消息占位
    const aiMessageId = (Date.now() + 1).toString();
    setMessages((prev) => [
      ...prev,
      { id: aiMessageId, role: 'assistant', content: '', timestamp: new Date() },
    ]);

    try {
      let accumulatedContent = '';
      await api.sendChatMessage(activeConversationId, userMessage.content, (token) => {
        accumulatedContent += token;
        setMessages((prev) =>
          prev.map((msg) =>
            msg.id === aiMessageId ? { ...msg, content: accumulatedContent } : msg
          )
        );
      });
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : '抱歉，AI 回复失败，请稍后重试';
      setMessages((prev) =>
        prev.map((msg) =>
          msg.id === aiMessageId
            ? { ...msg, content: `❌ ${errorMessage}` }
            : msg
        )
      );
    } finally {
      setIsLoading(false);
    }
  };

  // 清除当前会话历史
  const handleClearHistory = async () => {
    if (!activeConversationId) return;
    await api.deleteConversation(activeConversationId);
    setMessages([]);
  };

  return (
    <div style={styles.container}>
      <Sidebar
        activeConversationId={activeConversationId}
        onSelectConversation={handleSelectConversation}
      />
      <div style={styles.chatContainer}>
        {!activeConversationId ? (
          <div style={styles.welcomeContainer}>
            <h2>欢迎使用 AI 聊天</h2>
            <p>请在左侧选择或创建一个会话开始聊天</p>
          </div>
        ) : (
          <>
            <div style={styles.header}>
              <button onClick={handleClearHistory} style={styles.clearButton}>
                清除此会话
              </button>
            </div>
            <div style={styles.messagesContainer}>
              {isLoadingHistory ? (
                <div style={styles.loadingContainer}>
                  <span>加载中...</span>
                </div>
              ) : messages.length === 0 ? (
                <div style={styles.emptyContainer}>
                  <span>暂无对话记录，开始对话吧！</span>
                </div>
              ) : (
                messages.map((msg) => (
                  <div
                    key={msg.id}
                    style={{
                      ...styles.message,
                      ...(msg.role === 'user' ? styles.userMessage : styles.aiMessage),
                    }}
                  >
                    <div style={styles.messageRole}>
                      {msg.role === 'user' ? '我' : 'AI'}
                    </div>
                    <div style={styles.messageContent}>
                      {msg.content || <span style={styles.typing}>正在输入...</span>}
                    </div>
                  </div>
                ))
              )}
              <div ref={messagesEndRef} />
            </div>

            <div style={styles.inputContainer}>
              <input
                type="text"
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && !isLoading && handleSend()}
                placeholder="输入消息..."
                style={styles.input}
                disabled={isLoading}
              />
              <button
                onClick={handleSend}
                disabled={isLoading || !input.trim()}
                style={{
                  ...styles.sendButton,
                  ...(isLoading || !input.trim() ? styles.sendButtonDisabled : {}),
                }}
              >
                {isLoading ? '发送中...' : '发送'}
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
};

const styles: Record<string, React.CSSProperties> = {
  container: {
    display: 'flex',
    height: '100vh',
    backgroundColor: '#f7f7f8',
  },
  chatContainer: {
    flex: 1,
    display: 'flex',
    flexDirection: 'column',
  },
  welcomeContainer: {
    flex: 1,
    display: 'flex',
    flexDirection: 'column',
    alignItems: 'center',
    justifyContent: 'center',
    color: '#666',
  },
  header: {
    padding: '12px 20px',
    backgroundColor: '#fff',
    borderBottom: '1px solid #e5e5e5',
    display: 'flex',
    justifyContent: 'flex-end',
  },
  clearButton: {
    padding: '8px 16px',
    backgroundColor: '#ff4d4f',
    color: '#fff',
    border: 'none',
    borderRadius: '6px',
    cursor: 'pointer',
    fontSize: '14px',
  },
  messagesContainer: {
    flex: 1,
    overflowY: 'auto',
    padding: '20px',
  },
  loadingContainer: {
    display: 'flex',
    justifyContent: 'center',
    alignItems: 'center',
    height: '100%',
    color: '#999',
    fontSize: '16px',
  },
  emptyContainer: {
    display: 'flex',
    justifyContent: 'center',
    alignItems: 'center',
    height: '100%',
    color: '#999',
    fontSize: '16px',
  },
  message: {
    display: 'flex',
    marginBottom: '16px',
    maxWidth: '800px',
    margin: '0 auto 16px auto',
    width: '100%',
  },
  userMessage: {
    backgroundColor: '#e7f3ff',
    borderRadius: '8px',
    padding: '12px',
  },
  aiMessage: {
    backgroundColor: '#fff',
    borderRadius: '8px',
    padding: '12px',
    boxShadow: '0 1px 3px rgba(0,0,0,0.1)',
  },
  messageRole: {
    fontWeight: 'bold',
    marginRight: '12px',
    minWidth: '30px',
    color: '#333',
  },
  messageContent: {
    flex: 1,
    whiteSpace: 'pre-wrap',
    lineHeight: '1.6',
    color: '#333',
  },
  typing: {
    color: '#999',
    fontStyle: 'italic',
  },
  inputContainer: {
    display: 'flex',
    padding: '20px',
    backgroundColor: '#fff',
    borderTop: '1px solid #e5e5e5',
    gap: '10px',
  },
  input: {
    flex: 1,
    padding: '12px 16px',
    fontSize: '16px',
    border: '1px solid #e5e5e5',
    borderRadius: '8px',
    outline: 'none',
  },
  sendButton: {
    padding: '12px 24px',
    backgroundColor: '#10a37f',
    color: '#fff',
    border: 'none',
    borderRadius: '8px',
    cursor: 'pointer',
    fontSize: '16px',
  },
  sendButtonDisabled: {
    backgroundColor: '#ccc',
    cursor: 'not-allowed',
  },
};
