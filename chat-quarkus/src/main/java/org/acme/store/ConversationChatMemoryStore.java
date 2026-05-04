// 按会话的数据库聊天记忆存储
// 实现LangChain4j的ChatMemoryStore接口，按conversationId隔离消息
package org.acme.store;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * 按会话的数据库聊天记忆存储
 * 使用 userId:conversationId 格式作为 memoryId，实现会话级别的消息隔离
 */
@ApplicationScoped
public class ConversationChatMemoryStore implements ChatMemoryStore {

    private static final Logger LOG = Logger.getLogger(ConversationChatMemoryStore.class);

    @Inject
    ConversationMemoryOperations operations;

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        String[] parts = parseMemoryId(memoryId);
        String userId = parts[0];
        Long conversationId = Long.parseLong(parts[1]);
        return operations.getMessages(userId, conversationId);
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String[] parts = parseMemoryId(memoryId);
        String userId = parts[0];
        Long conversationId = Long.parseLong(parts[1]);
        operations.updateMessages(userId, conversationId, messages);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        String[] parts = parseMemoryId(memoryId);
        String userId = parts[0];
        Long conversationId = Long.parseLong(parts[1]);
        operations.deleteMessages(userId, conversationId);
    }

    /**
     * 解析 memoryId，格式为 "userId:conversationId"
     */
    private String[] parseMemoryId(Object memoryId) {
        String id = memoryId.toString();
        int colonIndex = id.lastIndexOf(':');
        if (colonIndex == -1) {
            // 向后兼容旧格式（只有 userId）
            return new String[]{id, "0"};
        }
        return new String[]{id.substring(0, colonIndex), id.substring(colonIndex + 1)};
    }

    /**
     * 构建 memoryId
     */
    public static String buildMemoryId(String userId, Long conversationId) {
        return userId + ":" + conversationId;
    }
}
