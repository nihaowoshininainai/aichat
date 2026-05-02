// 聊天记忆提供者工厂
// 为每个用户创建基于数据库的聊天记忆实例
package org.acme.memory;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.function.Supplier;

/**
 * 聊天记忆提供者工厂
 * 为每个用户创建基于数据库的聊天记忆实例，支持多轮对话
 * 实现 Supplier 接口以配合 @RegisterAiService 使用
 */
@ApplicationScoped
public class DatabaseChatMemoryProvider implements Supplier<ChatMemoryProvider> {

    // 最大记忆窗口大小（最近的消息数量）
    private static final int MAX_MESSAGES = 20;

    // 缓存的数据库存储实例
    private DatabaseChatMemoryStore store;

    @Override
    public ChatMemoryProvider get() {
        if (store == null) {
            store = new DatabaseChatMemoryStore();
        }
        
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(MAX_MESSAGES)
                .chatMemoryStore(store)
                .build();
    }
}
