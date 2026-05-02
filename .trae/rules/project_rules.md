# 项目规则

## 技术栈规范

### 前端（chat-react/）
- **包管理器**: Bun
- **框架**: React + TypeScript
- **构建工具**: Vite
- **代码检查**: ESLint

### 后端（chat-quarkus/）
- **语言**: Java
- **框架**: Quarkus
- **构建工具**: Maven

## 代码规范

### 通用规范
1. **命名规范**
   - 使用有意义的、描述性的变量名、函数名和类名
   - 禁止使用单字母变量名（除循环计数器 i, j, k 外）
   - 前端使用 camelCase 命名变量和函数，PascalCase 命名组件
   - 后端使用 camelCase 命名变量和方法，PascalCase 命名类

2. **注释要求**
   - 每个文件头部必须有文件注释，说明文件用途
   - 每个函数/方法必须有注释，说明：
     - 功能描述：这个方法做什么
     - 参数说明：每个参数的含义
     - 返回值说明：返回什么
   - 复杂逻辑必须有行内注释解释
   - 类必须有类级别注释，说明类的职责
   - 重要业务逻辑、算法实现必须添加注释说明
   - 注释使用中文

3. **代码结构**
   - 保持函数简洁，单一职责原则
   - 避免过长的函数（建议不超过 50 行）
   - 合理使用空行分隔不同逻辑块
   - 保持适当的缩进（2 空格用于前端，4 空格用于后端）

### 前端规范（React + TypeScript）
1. **组件开发**
   - 使用函数式组件
   - 使用 TypeScript 严格模式
   - Props 必须有明确的类型定义（interface 或 type）
   - 组件文件使用 PascalCase 命名
   - 每个组件单独一个文件

2. **状态管理**
   - 优先使用 React Hooks（useState, useEffect 等）
   - 复杂状态考虑使用 Context API 或状态管理库

3. **代码示例**
   ```typescript
   // 用户信息展示组件
   // 用于显示用户的基本信息，包括头像、昵称等
   interface UserInfoProps {
     username: string;    // 用户名
     avatarUrl: string;   // 头像URL
   }
   
   const UserInfo: React.FC<UserInfoProps> = ({ username, avatarUrl }) => {
     // 组件实现
   };
   ```

### 后端规范（Java + Quarkus）
1. **类设计**
   - 使用 Jakarta EE 标准
   - REST 资源类使用清晰的命名
   - 遵循 RESTful API 设计规范

2. **注释示例**
   ```java
   /**
    * 用户认证资源类
    * 提供用户登录、注册、token验证等认证相关功能
    */
   @Path("/auth")
   @ApplicationScoped
   public class AuthResource {
       
       /**
        * 用户登录接口
        * @param loginRequest 包含用户名和密码的登录请求对象
        * @return 登录成功后返回JWT token
        */
       @POST
       @Path("/login")
       public Response login(LoginRequest loginRequest) {
           // 实现逻辑
       }
   }
   ```

3. **异常处理**
   - 使用统一的异常处理机制
   - 返回清晰的错误信息
   - 记录必要的错误日志

## Git 提交规范
- 使用有意义的提交信息
- 提交信息格式：`[类型] 简要描述`
- 类型包括：feat（新功能）、fix（修复）、docs（文档）、style（格式）、refactor（重构）、test（测试）、chore（构建）

## 测试要求
- 前端：使用适当的测试框架编写单元测试
- 后端：编写单元测试和集成测试
- 关键业务逻辑必须有测试覆盖
