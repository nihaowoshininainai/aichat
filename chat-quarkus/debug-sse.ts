// 调试 SSE 响应格式
const BASE_URL = "http://localhost:8080";
const TEST_USER = `debug_user_${Date.now()}`;

async function registerAndLogin() {
  // 先注册
  const regRes = await fetch(`${BASE_URL}/auth/register`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username: TEST_USER, password: "password123", nickname: "调试用户" }),
  });
  console.log("注册响应:", regRes.status);
  const regData = await regRes.json();
  console.log("注册数据:", JSON.stringify(regData).substring(0, 100));
  return regData.token;
}

async function testSSE(token: string) {
  console.log("\n开始 SSE 请求...");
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
  let chunkCount = 0;
  
  for (let i = 0; i < 30; i++) {
    const { done, value } = await Promise.race([
      reader.read(),
      new Promise<{ done: true; value: undefined }>((resolve) =>
        setTimeout(() => resolve({ done: true, value: undefined }), 5000)
      ),
    ]);

    if (done) {
      console.log("\n流结束");
      break;
    }
    
    if (value) {
      chunkCount++;
      const chunk = decoder.decode(value, { stream: true });
      rawText += chunk;
      console.log(`\n块 ${i} (长度 ${chunk.length}):`);
      console.log(JSON.stringify(chunk.substring(0, 300)));
    }
  }

  console.log(`\n收到 ${chunkCount} 个数据块`);
  console.log("完整原始响应长度:", rawText.length);
  console.log("\n完整原始响应:");
  console.log(rawText);
  reader.releaseLock();
}

async function main() {
  try {
    const token = await registerAndLogin();
    if (!token) {
      console.log("获取 token 失败");
      return;
    }
    console.log("获取到 token:", token.substring(0, 30) + "...");
    await testSSE(token);
  } catch (e) {
    console.error("错误:", e);
  }
  process.exit(0);
}

main();
