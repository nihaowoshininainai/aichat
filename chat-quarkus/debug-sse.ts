// 调试 SSE 响应格式
const BASE_URL = "http://localhost:8080";

async function login() {
  const res = await fetch(`${BASE_URL}/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username: "testuser", password: "password123" }),
  });
  const data = await res.json();
  return data.token;
}

async function testSSE(token: string) {
  console.log("开始 SSE 请求...");
  const response = await fetch(`${BASE_URL}/chat/stream`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${token}`,
      "Content-Type": "text/plain",
      Accept: "text/event-stream",
    },
    body: "你好",
  });

  console.log("状态码:", response.status);
  console.log("Content-Type:", response.headers.get("content-type"));
  
  const reader = response.body?.getReader();
  if (!reader) {
    console.log("无法读取响应体");
    return;
  }

  const decoder = new TextDecoder();
  let rawText = "";
  
  for (let i = 0; i < 20; i++) {
    const { done, value } = await Promise.race([
      reader.read(),
      new Promise<{ done: true; value: undefined }>((resolve) =>
        setTimeout(() => resolve({ done: true, value: undefined }), 3000)
      ),
    ]);

    if (done) {
      console.log("流结束");
      break;
    }
    
    if (value) {
      const chunk = decoder.decode(value, { stream: true });
      rawText += chunk;
      console.log(`块 ${i} (长度 ${chunk.length}):`, JSON.stringify(chunk.substring(0, 200)));
    }
  }

  console.log("\n完整原始响应:");
  console.log(rawText);
  reader.releaseLock();
}

async function main() {
  try {
    const token = await login();
    console.log("获取到 token:", token.substring(0, 30) + "...");
    await testSSE(token);
  } catch (e) {
    console.error("错误:", e);
  }
  process.exit(0);
}

main();
