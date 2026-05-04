// 会话侧边栏组件
// 显示用户的会话列表，支持创建、删除、重命名、切换会话
import React, { useState, useEffect } from 'react';
import type { Conversation } from '../types';
import * as api from '../api';

interface SidebarProps {
  // 当前选中的会话ID
  activeConversationId: number | null;
  // 切换会话回调
  onSelectConversation: (id: number) => void;
}

export const Sidebar: React.FC<SidebarProps> = ({ activeConversationId, onSelectConversation }) => {
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editingTitle, setEditingTitle] = useState('');

  // 加载会话列表
  const loadConversations = async () => {
    const list = await api.getConversations();
    setConversations(list);
  };

  useEffect(() => {
    loadConversations();
  }, []);

  // 创建新会话
  const handleCreate = async () => {
    const newConv = await api.createConversation();
    if (newConv) {
      await loadConversations();
      onSelectConversation(newConv.id);
    }
  };

  // 删除会话
  const handleDelete = async (e: React.MouseEvent, id: number) => {
    e.stopPropagation();
    if (!confirm('确定要删除这个会话吗？')) return;
    await api.deleteConversation(id);
    await loadConversations();
    if (activeConversationId === id) {
      onSelectConversation(0);
    }
  };

  // 开始重命名
  const startRename = (e: React.MouseEvent, conv: Conversation) => {
    e.stopPropagation();
    setEditingId(conv.id);
    setEditingTitle(conv.title);
  };

  // 保存重命名
  const saveRename = async (id: number) => {
    if (editingTitle.trim()) {
      await api.renameConversation(id, editingTitle.trim());
      await loadConversations();
    }
    setEditingId(null);
    setEditingTitle('');
  };

  return (
    <div style={styles.sidebar}>
      <div style={styles.header}>
        <h2 style={styles.title}>对话列表</h2>
        <button onClick={handleCreate} style={styles.createButton}>
          + 新对话
        </button>
      </div>
      <div style={styles.list}>
        {conversations.length === 0 && (
          <p style={styles.empty}>暂无对话，点击上方"新对话"开始</p>
        )}
        {conversations.map((conv) => (
          <div
            key={conv.id}
            onClick={() => onSelectConversation(conv.id)}
            style={{
              ...styles.item,
              ...(conv.id === activeConversationId ? styles.activeItem : {}),
            }}
          >
            {editingId === conv.id ? (
              <input
                value={editingTitle}
                onChange={(e) => setEditingTitle(e.target.value)}
                onBlur={() => saveRename(conv.id)}
                onKeyDown={(e) => e.key === 'Enter' && saveRename(conv.id)}
                onClick={(e) => e.stopPropagation()}
                style={styles.input}
                autoFocus
              />
            ) : (
              <>
                <span style={styles.itemTitle}>{conv.title}</span>
                <div style={styles.actions}>
                  <button onClick={(e) => startRename(e, conv)} style={styles.actionButton}>
                    ✏️
                  </button>
                  <button onClick={(e) => handleDelete(e, conv.id)} style={styles.actionButton}>
                    🗑️
                  </button>
                </div>
              </>
            )}
          </div>
        ))}
      </div>
    </div>
  );
};

const styles: Record<string, React.CSSProperties> = {
  sidebar: {
    width: '280px',
    backgroundColor: '#202123',
    color: '#fff',
    display: 'flex',
    flexDirection: 'column',
    borderRight: '1px solid #333',
  },
  header: {
    padding: '16px',
    borderBottom: '1px solid #333',
  },
  title: {
    margin: '0 0 12px 0',
    fontSize: '18px',
  },
  createButton: {
    width: '100%',
    padding: '10px',
    backgroundColor: '#10a37f',
    color: '#fff',
    border: 'none',
    borderRadius: '6px',
    cursor: 'pointer',
    fontSize: '14px',
  },
  list: {
    flex: 1,
    overflowY: 'auto',
    padding: '8px',
  },
  empty: {
    color: '#888',
    textAlign: 'center',
    padding: '20px 0',
    fontSize: '14px',
  },
  item: {
    padding: '12px',
    borderRadius: '6px',
    cursor: 'pointer',
    marginBottom: '4px',
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  activeItem: {
    backgroundColor: '#343541',
  },
  itemTitle: {
    flex: 1,
    overflow: 'hidden',
    textOverflow: 'ellipsis',
    whiteSpace: 'nowrap',
    fontSize: '14px',
  },
  actions: {
    display: 'flex',
    gap: '4px',
  },
  actionButton: {
    background: 'none',
    border: 'none',
    cursor: 'pointer',
    fontSize: '14px',
    padding: '2px 4px',
    opacity: 0.6,
  },
  input: {
    width: '100%',
    padding: '4px 8px',
    backgroundColor: '#40414f',
    color: '#fff',
    border: '1px solid #555',
    borderRadius: '4px',
    fontSize: '14px',
  },
};
