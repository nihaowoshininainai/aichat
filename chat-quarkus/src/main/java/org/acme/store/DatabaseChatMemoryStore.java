// 数据库聊天记忆存储
// 实现LangChain4j的ChatMemoryStore接口，将聊天消息持久化到数据库
package org.acme.store;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;

/**
 * 数据库聊天记忆存储
 * 实现LangChain4j的ChatMemoryStore接口，支持消息持久化和多轮对话记忆
 */
@ApplicationScoped
public class DatabaseChatMemoryStore implements ChatMemoryStore {

    @Inject
    ChatMemoryOperations operations;

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        return operations.getMessages(memoryId.toString());
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        operations.updateMessages(memoryId.toString(), messages);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        operations.deleteMessages(memoryId.toString());
    }
}
