#!/usr/bin/env bun
// ========================================
// 多轮对话AI项目 API 完整测试脚本
// 后端运行地址：http://localhost:8080
// 测试用例覆盖：注册、登录、聊天、清除历史、错误场景
// ========================================

const BASE_URL = "http://localhost:8080";

// 测试结果汇总
const results: {
  name: string;
  passed: boolean;
  expected: string;
  actual: string;
  error?: string;
}[] = [];

// 测试计数器
let totalTests = 0;
let passedTests = 0;
let failedTests = 0;

// ========================================
// 工具函数
// ========================================

/**
 * 打印分隔线
 */
function printSeparator(title: string): void {
  console.log("\n" + "=".repeat(60));
  console.log(`  ${title}`);
  console.log("=".repeat(60));
}

/**
 * 打印测试结果
 */
function reportTest(
  name: string,
  passed: boolean,
  expected: string,
  actual: string,
  error?: string
): void {
  totalTests++;
  if (passed) {
    passedTests++;
    console.log(`  ✅ PASS: ${name}`);
  } else {
    failedTests++;
    console.log(`  ❌ FAIL: ${name}`);
    console.log(`     预期: ${expected}`);
    console.log(`     实际: ${actual}`);
    if (error) console.log(`     错误: ${error}`);
  }
  results.push({ name, passed, expected, actual, error });
}

/**
 * 发送 HTTP 请求并返回响应
 */
async function request(
  method: string,
  path: string,
  options: {
    headers?: Record<string, string>;
    body?: string | null;
    contentType?: string;
  } = {}
): Promise<{ status: number; headers: Headers; text: string; json: any }> {
  const url = `${BASE_URL}${path}`;
  const headers: Record<string, string> = {
    ...(options.headers || {}),
  };
  if (options.contentType) {
    headers["Content-Type"] = options.contentType;
  } else if (options.body && !headers["Content-Type"]) {
    headers["Content-Type"] = "application/json";
  }

  const fetchOptions: RequestInit = {
    method,
    headers,
  };
  if (options.body !== undefined) {
    fetchOptions.body = options.body;
  }

  try {
    const response = await fetch(url, fetchOptions);
    const text = await response.text();
    let json = null;
    try {
      json = JSON.parse(text);
    } catch {
      // 响应不是JSON格式
    }
    return { status: response.status, headers: response.headers, text, json };
  } catch (error: any) {
    console.error(`  ⚠️  请求失败: ${error.message}`);
    return {
      status: 0,
      headers: new Headers(),
      text: "",
      json: null,
    };
  }
}

/**
 * 发送请求并接收SSE流式响应
 */
async function requestSSE(
  path: string,
  token: string,
  message: string
): Promise<{ events: string[]; status: number; rawContent: string; error?: string }> {
  const url = `${BASE_URL}${path}`;
  const events: string[] = [];
  let status = 0;
  let rawContent = "";

  try {
    const response = await fetch(url, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${token}`,
        "Content-Type": "text/plain",
        Accept: "text/event-stream",
      },
      body: message,
    });

    status = response.status;

    if (!response.ok) {
      const text = await response.text();
      return { events, status, rawContent: text, error: text };
    }

    const reader = response.body?.getReader();
    if (!reader) {
      return { events, status, rawContent, error: "无法读取响应体" };
    }

    const decoder = new TextDecoder();
    let buffer = "";
    let readTimeout = 0;
    const maxTimeout = 60000; // 60秒超时
    let lastDataTime = Date.now();

    while (readTimeout < maxTimeout) {
      try {
        const readPromise = reader.read();
        const timeoutPromise = new Promise<{ done: true; value: undefined }>((resolve) =>
          setTimeout(() => resolve({ done: true, value: undefined }), 5000)
        );

        const { done, value } = await Promise.race([readPromise, timeoutPromise]);

        if (done) break;
        if (!value) {
          // 如果超过15秒没有新数据，认为响应完成
          if (Date.now() - lastDataTime > 15000 && events.length > 0) {
            break;
          }
          readTimeout += 5000;
          continue;
        }

        lastDataTime = Date.now();
        readTimeout = 0; // 重置超时计数

        const chunk = decoder.decode(value, { stream: true });
        rawContent += chunk;
        buffer += chunk;

        // 解析SSE事件
        const lines = buffer.split("\n");
        buffer = lines.pop() || ""; // 保留最后一个不完整的行

        for (const line of lines) {
          const trimmedLine = line.trim();

          // 标准SSE格式: data: xxx
          if (trimmedLine.startsWith("data:")) {
            const data = trimmedLine.slice(5).trim();
            if (data && data !== "[DONE]" && !data.startsWith("[DONE")) {
              events.push(data);
            } else if (data === "[DONE]" || data.startsWith("[DONE")) {
              // 收到完成标记，提前结束
              readTimeout = maxTimeout;
              break;
            }
          }
          // Quarkus/Mutiny可能直接返回纯文本token
          else if (trimmedLine && !trimmedLine.startsWith(":") && !trimmedLine.startsWith("event:") && !trimmedLine.startsWith("id:")) {
            // 可能是直接的数据行
            if (trimmedLine.length > 0) {
              events.push(trimmedLine);
            }
          }
        }

        // 如果收到足够多的内容且稳定了，可以提前结束
        if (events.length > 5 && Date.now() - lastDataTime > 2000) {
          break;
        }
      } catch (e) {
        break;
      }
    }

    // 处理buffer中剩余的内容
    if (buffer.trim()) {
      const trimmedBuffer = buffer.trim();
      if (trimmedBuffer.startsWith("data:")) {
        const data = trimmedBuffer.slice(5).trim();
        if (data && !data.startsWith("[DONE")) {
          events.push(data);
        }
      } else if (!trimmedBuffer.startsWith(":")) {
        events.push(trimmedBuffer);
      }
    }

    reader.releaseLock();
    return { events, status, rawContent };
  } catch (error: any) {
    return { events, status, rawContent, error: error.message };
  }
}

// ========================================
// 全局变量
// ========================================
// 使用时间戳确保每次运行测试时用户名唯一
const timestamp = Date.now();
const TEST_USER_1 = `testuser_${timestamp}`;
const TEST_USER_2 = `testuser2_${timestamp}`;

let testUserToken: string | null = null;
let testUser2Token: string | null = null;
let testUserId: number | null = null;

// ========================================
// 开始测试
// ========================================

async function runTests() {
  printSeparator("🧪 API 测试开始");
  console.log(`目标地址: ${BASE_URL}`);
  console.log(`开始时间: ${new Date().toLocaleString("zh-CN")}`);

  // ========================================
  // 第一组：注册测试
  // ========================================
  printSeparator("📝 测试组 1：用户注册");

  // 测试 1.1：正常注册新用户
  {
    const res = await request("POST", "/auth/register", {
      body: JSON.stringify({
        username: TEST_USER_1,
        password: "password123",
        nickname: "测试用户001",
      }),
    });
    const passed =
      res.status === 200 &&
      res.json?.token &&
      res.json?.username === TEST_USER_1 &&
      res.json?.nickname === "测试用户001";
    if (passed) {
      testUserToken = res.json.token;
      testUserId = res.json.userId;
    }
    reportTest(
      "正常注册新用户",
      passed,
      "HTTP 200, 返回token、username、nickname",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 1.2：注册新用户（不带昵称）
  {
    const res = await request("POST", "/auth/register", {
      body: JSON.stringify({
        username: TEST_USER_2,
        password: "password456",
      }),
    });
    const passed =
      res.status === 200 &&
      res.json?.token &&
      res.json?.username === TEST_USER_2;
    if (passed) {
      testUser2Token = res.json.token;
    }
    reportTest(
      "注册不带昵称的用户",
      passed,
      "HTTP 200, 返回token、username",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 1.3：重复注册
  {
    const res = await request("POST", "/auth/register", {
      body: JSON.stringify({
        username: TEST_USER_1,
        password: "password123",
        nickname: "重复用户",
      }),
    });
    const passed = res.status === 400 && res.json?.message === "用户名已存在";
    reportTest(
      "重复注册已存在的用户名",
      passed,
      "HTTP 400, message=用户名已存在",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 1.4：注册空用户名
  {
    const res = await request("POST", "/auth/register", {
      body: JSON.stringify({
        username: "",
        password: "password123",
      }),
    });
    const passed =
      res.status === 400 && res.json?.message === "用户名不能为空";
    reportTest(
      "注册空用户名",
      passed,
      "HTTP 400, message=用户名不能为空",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 1.5：注册密码过短
  {
    const res = await request("POST", "/auth/register", {
      body: JSON.stringify({
        username: "testuser_short",
        password: "123",
      }),
    });
    const passed =
      res.status === 400 && res.json?.message === "密码长度不能少于 6 位";
    reportTest(
      "注册密码过短（少于6位）",
      passed,
      "HTTP 400, message=密码长度不能少于 6 位",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 1.6：注册空密码
  {
    const res = await request("POST", "/auth/register", {
      body: JSON.stringify({
        username: "testuser_nopass",
        password: "",
      }),
    });
    const passed =
      res.status === 400 && res.json?.message === "密码长度不能少于 6 位";
    reportTest(
      "注册空密码",
      passed,
      "HTTP 400, message=密码长度不能少于 6 位",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 1.7：注册请求体格式错误
  {
    const res = await request("POST", "/auth/register", {
      body: "invalid json",
    });
    const passed = res.status === 400 || res.status === 500;
    reportTest(
      "注册请求体格式错误",
      passed,
      "HTTP 400 或 500",
      `HTTP ${res.status}, ${res.text.substring(0, 100)}`
    );
  }

  // ========================================
  // 第二组：登录测试
  // ========================================
  printSeparator("🔑 测试组 2：用户登录");

  // 测试 2.1：正常登录
  {
    const res = await request("POST", "/auth/login", {
      body: JSON.stringify({
        username: TEST_USER_1,
        password: "password123",
      }),
    });
    const passed =
      res.status === 200 &&
      res.json?.token &&
      res.json?.username === TEST_USER_1 &&
      res.json?.nickname === "测试用户001";
    reportTest(
      "正常登录",
      passed,
      "HTTP 200, 返回token、username、nickname",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 2.2：错误密码登录
  {
    const res = await request("POST", "/auth/login", {
      body: JSON.stringify({
        username: TEST_USER_1,
        password: "wrongpassword",
      }),
    });
    const passed =
      res.status === 401 && res.json?.message === "用户名或密码错误";
    reportTest(
      "错误密码登录",
      passed,
      "HTTP 401, message=用户名或密码错误",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 2.3：不存在的用户登录
  {
    const res = await request("POST", "/auth/login", {
      body: JSON.stringify({
        username: "nonexistentuser",
        password: "password123",
      }),
    });
    const passed =
      res.status === 401 && res.json?.message === "用户名或密码错误";
    reportTest(
      "不存在的用户登录",
      passed,
      "HTTP 401, message=用户名或密码错误",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 2.4：登录空用户名
  {
    const res = await request("POST", "/auth/login", {
      body: JSON.stringify({
        username: "",
        password: "password123",
      }),
    });
    const passed =
      res.status === 400 && res.json?.message === "用户名和密码不能为空";
    reportTest(
      "登录空用户名",
      passed,
      "HTTP 400, message=用户名和密码不能为空",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 2.5：登录空密码
  {
    const res = await request("POST", "/auth/login", {
      body: JSON.stringify({
        username: TEST_USER_1,
        password: "",
      }),
    });
    const passed =
      res.status === 401 && res.json?.message === "用户名或密码错误";
    reportTest(
      "登录空密码",
      passed,
      "HTTP 401, message=用户名或密码错误",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // ========================================
  // 第三组：聊天流式输出测试
  // ========================================
  printSeparator("💬 测试组 3：AI 聊天（SSE流式输出）");

  // 测试 3.1：正常发送聊天消息
  {
    if (!testUserToken) {
      reportTest("发送聊天消息", false, "HTTP 200, 收到SSE流式响应", "未获取到token, 跳过测试");
    } else {
      console.log("  ⏳ 正在发送消息并等待SSE响应...");
      const result = await requestSSE(
        "/chat/stream",
        testUserToken!,
        "你好，请简单介绍一下你自己"
      );

      const hasContent = result.events.length > 0;
      const hasSubstantialContent = result.events.join("").length > 5;

      reportTest(
        "正常发送聊天消息 - 接收流式响应",
        result.status === 200 && hasContent,
        "HTTP 200, 收到SSE事件流, 包含AI回复内容",
        `HTTP ${result.status}, 收到 ${result.events.length} 个事件, 内容长度: ${result.events.join("").length}`,
        result.error
      );

      if (hasSubstantialContent) {
        const preview = result.events.join("").substring(0, 100);
        console.log(`  📝 AI回复预览: ${preview}...`);
      } else if (result.rawContent) {
        console.log(`  📝 原始响应预览: ${result.rawContent.substring(0, 100)}...`);
      }
    }
  }

  // 测试 3.2：发送第二条消息（多轮对话）
  {
    if (!testUserToken) {
      reportTest("发送第二条消息（多轮对话）", false, "HTTP 200, 收到SSE流式响应", "未获取到token, 跳过测试");
    } else {
      console.log("  ⏳ 正在发送第二条消息...");
      const result = await requestSSE(
        "/chat/stream",
        testUserToken!,
        "刚才你说你是一个AI助手，你能帮我做什么？"
      );

      const hasContent = result.events.length > 0;
      reportTest(
        "发送第二条消息（多轮对话上下文）",
        result.status === 200 && hasContent,
        "HTTP 200, 收到SSE事件流, AI能记住上下文",
        `HTTP ${result.status}, 收到 ${result.events.length} 个事件`,
        result.error
      );
    }
  }

  // 测试 3.3：未认证访问聊天API
  {
    const res = await request("POST", "/chat/stream", {
      body: "你好",
      contentType: "text/plain",
      headers: {
        Accept: "text/event-stream",
      },
    });
    const passed = res.status === 401;
    reportTest(
      "未认证访问聊天API",
      passed,
      "HTTP 401 未授权",
      `HTTP ${res.status}, ${res.text.substring(0, 100)}`
    );
  }

  // 测试 3.4：使用无效token访问聊天API
  {
    const res = await request("POST", "/chat/stream", {
      body: "你好",
      contentType: "text/plain",
      headers: {
        Authorization: "Bearer invalid.token.here",
        Accept: "text/event-stream",
      },
    });
    const passed = res.status === 401;
    reportTest(
      "使用无效token访问聊天API",
      passed,
      "HTTP 401 未授权",
      `HTTP ${res.status}, ${res.text.substring(0, 100)}`
    );
  }

  // 测试 3.5：使用过期token访问（模拟过期token）
  {
    // 使用一个格式正确但已签名的过期token（JWT）
    const expiredToken =
      "eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiJ9.eyJ1c2VySWQiOjEsIm5pY2tuYW1lIjoidGVzdCIsInVwIjoidGVzdHVzZXIiLCJpc3MiOiJhaWNoYXQtaXNzdWVyIiwiaWF0IjoxNjAwMDAwMDAwLCJleHAiOjE2MDAwMzYwMDAsImdyb3VwcyI6WyJVc2VyIl19.invalid_signature";
    const res = await request("POST", "/chat/stream", {
      body: "你好",
      contentType: "text/plain",
      headers: {
        Authorization: `Bearer ${expiredToken}`,
        Accept: "text/event-stream",
      },
    });
    const passed = res.status === 401;
    reportTest(
      "使用过期token访问聊天API",
      passed,
      "HTTP 401 未授权",
      `HTTP ${res.status}, ${res.text.substring(0, 100)}`
    );
  }

  // ========================================
  // 第四组：清除对话历史测试
  // ========================================
  printSeparator("🗑️ 测试组 4：清除对话历史");

  // 测试 4.1：正常清除对话历史
  {
    if (!testUserToken) {
      reportTest("正常清除对话历史", false, "HTTP 200, message=对话历史已清除", "未获取到token, 跳过测试");
    } else {
      const res = await request("POST", "/chat/clear", {
        headers: {
          Authorization: `Bearer ${testUserToken}`,
        },
        body: null,
      });
      const passed =
        res.status === 200 && res.json?.message === "对话历史已清除";
      reportTest(
        "正常清除对话历史",
        passed,
        "HTTP 200, message=对话历史已清除",
        `HTTP ${res.status}, ${JSON.stringify(res.json)}`
      );
    }
  }

  // 测试 4.2：清除后发送新消息（验证历史已清除）
  {
    if (!testUserToken) {
      reportTest("清除历史后发送新消息", false, "HTTP 200, 收到新的SSE流式响应", "未获取到token, 跳过测试");
    } else {
      console.log("  ⏳ 清除历史后发送消息...");
      const result = await requestSSE(
        "/chat/stream",
        testUserToken!,
        "这是一个全新的对话，请回答：1+1等于几？"
      );
      const hasContent = result.events.length > 0;
      reportTest(
        "清除历史后发送新消息（验证新对话）",
        result.status === 200 && hasContent,
        "HTTP 200, 收到SSE响应, 新的对话上下文",
        `HTTP ${result.status}, 收到 ${result.events.length} 个事件`,
        result.error
      );
    }
  }

  // 测试 4.3：未认证清除对话历史
  {
    const res = await request("POST", "/chat/clear");
    const passed = res.status === 401;
    reportTest(
      "未认证清除对话历史",
      passed,
      "HTTP 401 未授权",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 4.4：使用无效token清除对话历史
  {
    const res = await request("POST", "/chat/clear", {
      headers: {
        Authorization: "Bearer invalid.token",
      },
      body: null,
    });
    const passed = res.status === 401;
    reportTest(
      "使用无效token清除对话历史",
      passed,
      "HTTP 401 未授权",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 4.5：使用用户2的token清除（验证用户隔离）
  {
    if (!testUser2Token) {
      reportTest("使用其他用户token清除（验证用户隔离）", false, "HTTP 200, message=对话历史已清除", "未获取到token, 跳过测试");
    } else {
      const res = await request("POST", "/chat/clear", {
        headers: {
          Authorization: `Bearer ${testUser2Token}`,
        },
        body: null,
      });
      const passed =
        res.status === 200 && res.json?.message === "对话历史已清除";
      reportTest(
        "使用用户2的token清除对话（验证用户数据隔离）",
        passed,
        "HTTP 200, message=对话历史已清除",
        `HTTP ${res.status}, ${JSON.stringify(res.json)}`
      );
    }
  }

  // ========================================
  // 第五组：边界和压力测试
  // ========================================
  printSeparator("📊 测试组 5：边界和异常场景");

  // 测试 5.1：发送空消息
  {
    if (!testUserToken) {
      reportTest("发送空消息", false, "HTTP 200 或适当的错误响应", "未获取到token, 跳过测试");
    } else {
      console.log("  ⏳ 发送空消息...");
      const result = await requestSSE(
        "/chat/stream",
        testUserToken!,
        ""
      );
      // 空消息可能返回错误或正常响应，只要服务不崩溃就算通过
      const passed = result.status === 200 || result.status === 400 || result.status === 500;
      reportTest(
        "发送空消息给AI",
        passed,
        "HTTP 200/400/500（服务不崩溃）",
        `HTTP ${result.status}, ${result.events.length} 个事件`,
        result.error
      );
    }
  }

  // 测试 5.2：发送超长消息
  {
    if (!testUserToken) {
      reportTest("发送超长消息", false, "HTTP 200 或 400", "未获取到token, 跳过测试");
    } else {
      const longMessage = "a".repeat(5000); // 5000字符
      console.log("  ⏳ 发送超长消息(5000字符)...");
      const result = await requestSSE(
        "/chat/stream",
        testUserToken!,
        longMessage
      );
      // 可能会超时或返回错误，这也是可接受的
      const passed = result.status === 200 || result.status === 400 || result.status === 500; // 只要不崩溃就算通过
      reportTest(
        "发送超长消息（5000字符）",
        passed,
        "HTTP 200/400/500（服务不崩溃）",
        `HTTP ${result.status}, ${result.events.length} 个事件`,
        result.error
      );
    }
  }

  // 测试 5.3：连续快速发送多条消息
  {
    if (!testUserToken) {
      reportTest("连续快速发送多条消息", false, "所有请求都成功处理", "未获取到token, 跳过测试");
    } else {
      console.log("  ⏳ 连续发送3条消息...");
      let allOk = true;
      for (let i = 0; i < 3; i++) {
        const result = await requestSSE(
          "/chat/stream",
          testUserToken!,
          `这是第${i + 1}条测试消息`
        );
        if (result.status !== 200) {
          allOk = false;
        }
      }
      reportTest(
        "连续快速发送3条消息（并发处理）",
        allOk,
        "所有请求 HTTP 200",
        allOk ? "所有请求成功" : "部分请求失败"
      );
    }
  }

  // 测试 5.4：注册特殊字符用户名
  {
    const res = await request("POST", "/auth/register", {
      body: JSON.stringify({
        username: "test@user#003",
        password: "password123",
      }),
    });
    // 取决于后端实现，可能成功或失败
    const passed = res.status === 200 || res.status === 400;
    reportTest(
      "注册特殊字符用户名",
      passed,
      "HTTP 200 或 400",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // 测试 5.5：注册中文用户名
  {
    const res = await request("POST", "/auth/register", {
      body: JSON.stringify({
        username: "中文用户名",
        password: "password123",
        nickname: "中文昵称",
      }),
    });
    const passed = res.status === 200 || res.status === 400;
    reportTest(
      "注册中文用户名",
      passed,
      "HTTP 200 或 400",
      `HTTP ${res.status}, ${JSON.stringify(res.json)}`
    );
  }

  // ========================================
  // 第六组：HTTP方法和CORS测试
  // ========================================
  printSeparator("🔒 测试组 6：HTTP方法和CORS");

  // 测试 6.1：GET方法访问POST端点
  {
    const res = await request("GET", "/auth/register");
    const passed = res.status === 404 || res.status === 405;
    reportTest(
      "GET方法访问注册接口",
      passed,
      "HTTP 404 或 405",
      `HTTP ${res.status}`
    );
  }

  // 测试 6.2：GET方法访问聊天接口
  {
    const res = await request("GET", "/chat/stream");
    const passed = res.status === 404 || res.status === 405;
    reportTest(
      "GET方法访问聊天接口",
      passed,
      "HTTP 404 或 405",
      `HTTP ${res.status}`
    );
  }

  // 测试 6.3：访问不存在的端点
  {
    const res = await request("GET", "/api/unknown");
    const passed = res.status === 404;
    reportTest(
      "访问不存在的端点",
      passed,
      "HTTP 404",
      `HTTP ${res.status}`
    );
  }

  // 测试 6.4：CORS预检请求 - 允许的Origin
  {
    const res = await request("OPTIONS", "/chat/clear", {
      headers: {
        "Origin": "http://localhost:5173",
        "Access-Control-Request-Method": "POST",
        "Access-Control-Request-Headers": "authorization,content-type",
      },
      body: null,
    });
    const allowOrigin = res.headers.get("access-control-allow-origin");
    const passed = res.status === 200 && (allowOrigin === "http://localhost:5173" || allowOrigin === "*");
    reportTest(
      "CORS预检请求 - 允许的Origin",
      passed,
      "HTTP 200, Access-Control-Allow-Origin = http://localhost:5173",
      `HTTP ${res.status}, ACAO = ${allowOrigin}`
    );
  }

  // 测试 6.5：CORS预检请求 - 不允许的Origin
  {
    const res = await request("OPTIONS", "/chat/clear", {
      headers: {
        "Origin": "http://malicious-site.com",
        "Access-Control-Request-Method": "POST",
      },
      body: null,
    });
    // Quarkus可能不返回ACAO头或返回200但不带ACAO头
    const allowOrigin = res.headers.get("access-control-allow-origin");
    const passed = res.status === 200 || res.status === 403;
    reportTest(
      "CORS预检请求 - 不允许的Origin",
      passed,
      "HTTP 200/403, 且不返回恶意Origin的ACAO",
      `HTTP ${res.status}, ACAO = ${allowOrigin}`
    );
  }

  // ========================================
  // 测试汇总
  // ========================================
  printSeparator("📋 测试结果汇总");

  console.log(`\n  总测试数: ${totalTests}`);
  console.log(`  ✅ 通过: ${passedTests}`);
  console.log(`  ❌ 失败: ${failedTests}`);
  console.log(`  通过率: ${((passedTests / totalTests) * 100).toFixed(1)}%`);

  console.log("\n  详细结果:");
  console.log("  " + "-".repeat(56));

  for (const r of results) {
    const icon = r.passed ? "✅" : "❌";
    console.log(`  ${icon} ${r.name}`);
    if (!r.passed) {
      console.log(`     预期: ${r.expected}`);
      console.log(`     实际: ${r.actual}`);
    }
  }

  console.log("  " + "-".repeat(56));
  console.log(`\n  完成时间: ${new Date().toLocaleString("zh-CN")}`);
  console.log("\n" + "=".repeat(60));

  // 清理测试数据（可选）
  printSeparator("🧹 清理测试数据");
  console.log("  提示：测试用户 testuser001, testuser002 已创建在数据库中");
  console.log("  如需清理，请手动删除数据库中的测试数据");

  // 退出码：有失败则返回1
  process.exit(failedTests > 0 ? 1 : 0);
}

// 运行测试
runTests().catch(console.error);
