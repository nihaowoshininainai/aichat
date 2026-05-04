// 认证上下文
// 提供全局的用户认证状态和登录/登出功能
import React, { createContext, useContext, useState, useEffect } from 'react';
import * as api from '../api';

// 用户信息接口
interface User {
  token: string;
  userId: number;
  username: string;
  nickname: string;
}

// 认证上下文接口
interface AuthContextType {
  user: User | null;
  login: (username: string, password: string) => Promise<void>;
  register: (username: string, password: string, nickname?: string) => Promise<void>;
  logout: () => void;
  isAuthenticated: boolean;
}

const AuthContext = createContext<AuthContextType | null>(null);

/**
 * 认证提供者组件
 * @param children 子组件
 */
export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);

  // 页面加载时从 localStorage 恢复用户信息
  useEffect(() => {
    const storedUser = localStorage.getItem('user');
    if (storedUser) {
      setUser(JSON.parse(storedUser));
    }
  }, []);

  /**
   * 用户登录
   * @param username 用户名
   * @param password 密码
   */
  const login = async (username: string, password: string) => {
    const token = await api.login(username, password);
    if (!token) {
      throw new Error('登录失败');
    }

    // 解析 token 获取用户信息
    const userData = parseToken(token);
    setUser(userData);
    localStorage.setItem('user', JSON.stringify(userData));
  };

  /**
   * 用户注册
   * @param username 用户名
   * @param password 密码
   * @param nickname 昵称（可选）
   */
  const register = async (username: string, password: string, nickname?: string) => {
    const success = await api.register(username, password);
    if (!success) {
      throw new Error('注册失败');
    }

    // 注册成功后自动登录
    await login(username, password);
  };

  /**
   * 用户登出
   */
  const logout = () => {
    setUser(null);
    localStorage.removeItem('user');
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        login,
        register,
        logout,
        isAuthenticated: !!user,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

/**
 * 使用认证上下文的 Hook
 * @returns 认证上下文对象
 */
export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth 必须在 AuthProvider 内部使用');
  }
  return context;
};

/**
 * 解析 JWT token 获取用户信息
 * @param token JWT token
 * @returns 用户信息对象
 */
function parseToken(token: string): User {
  const payload = JSON.parse(atob(token.split('.')[1]));
  return {
    token,
    userId: payload.userId || payload.sub || 0,
    username: payload.preferred_username || payload.username || '',
    nickname: payload.nickname || '',
  };
}
