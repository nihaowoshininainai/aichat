// 声明式 AI 聊天服务接口
// 使用 LangChain4j 的 @RegisterAiService 注解，Quarkus 会自动生成实现
package org.acme.service;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import io.quarkiverse.langchain4j.RegisterAiService;
import io.smallrye.mutiny.Multi;
import org.acme.memory.DatabaseChatMemoryProvider;

/**
 * AI 聊天服务接口
 * 使用声明式 AI 服务与 Ollama 模型交互，支持流式输出和多轮对话
 * Quarkus LangChain4j 会自动生成该接口的实现
 */
@RegisterAiService(
    chatMemoryProviderSupplier = DatabaseChatMemoryProvider.class
)
@SystemMessage("你是一个有帮助的 AI 助手。请用简洁、准确的方式回答用户的问题。")
public interface ChatAiService {

    /**
     * 流式聊天方法
     * @param userId 用户 ID，用于标识不同的对话上下文
     * @param userMessage 用户发送的消息
     * @return 返回 Multi<String> 流式 token 流
     */
    Multi<String> chat(@MemoryId String userId, @UserMessage String userMessage);
}
