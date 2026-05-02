// 自定义聊天记忆提供者
// 为每个用户创建独立的数据库持久化聊天记忆
package org.acme.config;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import jakarta.enterprise.inject.spi.CDI;
import org.acme.store.DatabaseChatMemoryStore;
import java.util.function.Supplier;

/**
 * 自定义聊天记忆提供者
 * 使用数据库持久化存储，支持多轮对话记忆
 * 必须实现 Supplier<ChatMemoryProvider> 接口并包含无参构造函数
 */
public class PersistentChatMemoryProvider implements Supplier<ChatMemoryProvider> {

    @Override
    public ChatMemoryProvider get() {
        // 通过 CDI 上下文获取 DatabaseChatMemoryStore
        DatabaseChatMemoryStore chatMemoryStore = CDI.current().select(DatabaseChatMemoryStore.class).get();
        
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(20)  // 最多保留20条消息
                .chatMemoryStore(chatMemoryStore)
                .build();
    }
}
