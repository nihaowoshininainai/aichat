// 类型定义文件
// 定义应用中使用的所有 TypeScript 类型

// 聊天消息接口
export interface Message {
  // 消息唯一标识
  id: string;
  // 消息角色：user（用户）或 assistant（AI助手）
  role: 'user' | 'assistant';
  // 消息内容文本
  content: string;
  // 消息发送时间戳
  timestamp: Date;
}

// 会话接口
export interface Conversation {
  // 会话ID
  id: number;
  // 会话标题
  title: string;
  // 创建时间戳
  createdAt: number;
  // 最后更新时间戳
  updatedAt: number;
}
