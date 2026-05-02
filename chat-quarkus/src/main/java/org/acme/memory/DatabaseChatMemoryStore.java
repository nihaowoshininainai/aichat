// 数据库聊天记忆提供者
// 将 LangChain4j 的对话历史持久化到 PostgreSQL 数据库
package org.acme.memory;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 数据库聊天记忆存储实现
 * 将 LangChain4j 的对话历史保存到数据库，实现持久化
 */
@ApplicationScoped
public class DatabaseChatMemoryStore implements ChatMemoryStore {

    private static final Logger LOG = Logger.getLogger(DatabaseChatMemoryStore.class);

    // 内存缓存，提高读取性能
    private final Map<Object, List<ChatMessage>> cache = new ConcurrentHashMap<>();

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        String userId = memoryId.toString();
        
        // 先从缓存读取
        if (cache.containsKey(memoryId)) {
            return cache.get(memoryId);
        }

        // 从数据库读取
        List<ChatMessage> messages = loadFromDatabase(userId);
        cache.put(memoryId, messages);
        
        LOG.debugf("从数据库加载用户 %s 的对话历史，共 %d 条消息", userId, messages.size());
        return messages;
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String userId = memoryId.toString();
        
        // 更新缓存
        cache.put(memoryId, new ArrayList<>(messages));
        
        // 异步保存到数据库
        saveToDatabase(userId, messages);
        
        LOG.debugf("更新用户 %s 的对话历史，共 %d 条消息", userId, messages.size());
    }

    @Override
    public void deleteMessages(Object memoryId) {
        String userId = memoryId.toString();
        
        // 清除缓存
        cache.remove(memoryId);
        
        // 从数据库删除
        org.acme.entity.ChatMessage.deleteByUserId(userId);
        
        LOG.infof("已删除用户 %s 的所有对话历史", userId);
    }

    /**
     * 从数据库加载消息
     * @param userId 用户 ID
     * @return 消息列表
     */
    private List<ChatMessage> loadFromDatabase(String userId) {
        List<org.acme.entity.ChatMessage> dbMessages = org.acme.entity.ChatMessage.findByUserId(userId);
        
        return dbMessages.stream()
                .map(this::convertToLangChainMessage)
                .collect(Collectors.toList());
    }

    /**
     * 保存消息到数据库
     * @param userId 用户 ID
     * @param messages 消息列表
     */
    private void saveToDatabase(String userId, List<ChatMessage> messages) {
        // 先删除该用户的所有旧消息
        org.acme.entity.ChatMessage.deleteByUserId(userId);
        
        // 批量插入新消息
        int order = 0;
        for (ChatMessage message : messages) {
            // 跳过系统消息，不持久化
            if (message instanceof SystemMessage) {
                continue;
            }
            
            org.acme.entity.ChatMessage dbMessage = new org.acme.entity.ChatMessage();
            dbMessage.userId = userId;
            dbMessage.messageOrder = order++;
            dbMessage.createdAt = System.currentTimeMillis();
            
            // 根据消息类型保存
            if (message instanceof UserMessage) {
                dbMessage.role = "user";
                dbMessage.content = extractText((UserMessage) message);
            } else if (message instanceof AiMessage) {
                dbMessage.role = "assistant";
                dbMessage.content = ((AiMessage) message).text();
            }
            
            dbMessage.persist();
        }
    }

    /**
     * 将 LangChain4j 消息转换为数据库消息
     * @param dbMessage 数据库消息实体
     * @return LangChain4j 消息对象
     */
    private ChatMessage convertToLangChainMessage(org.acme.entity.ChatMessage dbMessage) {
        if ("user".equals(dbMessage.role)) {
            return UserMessage.from(dbMessage.content);
        } else if ("assistant".equals(dbMessage.role)) {
            return AiMessage.from(dbMessage.content);
        } else {
            return SystemMessage.from(dbMessage.content);
        }
    }

    /**
     * 从 UserMessage 中提取文本内容
     * @param message 用户消息
     * @return 文本内容
     */
    private String extractText(UserMessage message) {
        return message.contents().stream()
                .filter(c -> c instanceof TextContent)
                .map(c -> ((TextContent) c).text())
                .collect(Collectors.joining("\n"));
    }
}
