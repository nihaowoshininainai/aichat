# AI Chat 聊天应用

一个基于 React + Quarkus 的 AI 聊天应用，支持多会话管理和流式消息响应。

## 项目架构

```
aichat/
├── chat-react/        # 前端应用（React + TypeScript）
├── chat-quarkus/      # 后端服务（Quarkus + Java）
└── imgs/              # 项目截图
```

## 技术栈

| 层级 | 技术 | 说明 |
|------|------|------|
| 前端 | React 18 + TypeScript | 用户界面 |
| 构建 | Vite | 快速开发构建 |
| 后端 | Quarkus | 高性能 Java 框架 |
| 认证 | JWT | 无状态身份验证 |
| 数据库 | PostgreSQL (开发) | 关系型数据库 |

## 主要功能

1. **用户认证** - 登录/注册功能，基于 JWT 令牌
2. **会话管理** - 创建、切换、删除聊天会话
3. **流式聊天** - 支持 SSE 实时消息推送
4. **历史记录** - 自动保存聊天历史

## 快速开始

### 后端启动

```bash
cd chat-quarkus
./mvnw quarkus:dev
```

服务运行在 `http://localhost:8080`

### 前端启动

```bash
cd chat-react
bun install
bun run dev
```

应用运行在 `http://localhost:5173`

## 项目截图

### 登录页面
![登录页面](imgs/1.png)

### 聊天界面
![聊天界面](imgs/2.png)

### 会话管理
![会话管理](imgs/3.png)

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/auth/login` | POST | 用户登录 |
| `/auth/register` | POST | 用户注册 |
| `/chat/send` | POST | 发送消息 |
| `/chat/history/{id}` | GET | 获取历史消息 |
| `/conversation` | GET/POST | 会话管理 |
