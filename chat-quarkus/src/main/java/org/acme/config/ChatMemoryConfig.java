// LangChain4j配置类
// 配置AI聊天服务的聊天记忆存储
package org.acme.config;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.acme.store.DatabaseChatMemoryStore;

import jakarta.inject.Inject;

/**
 * 聊天记忆提供者配置
 * 为每个用户创建独立的聊天记忆，使用数据库持久化存储
 */
@ApplicationScoped
@RegisterForReflection
public class ChatMemoryConfig {

    @Inject
    DatabaseChatMemoryStore chatMemoryStore;

    @Produces
    @ApplicationScoped
    public ChatMemoryProvider chatMemoryProvider() {
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(20)
                .chatMemoryStore(chatMemoryStore)
                .build();
    }
}
