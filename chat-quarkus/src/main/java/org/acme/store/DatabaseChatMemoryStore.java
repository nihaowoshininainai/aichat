package org.acme.store;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库聊天记忆存储实现
 * 将聊天消息持久化到PostgreSQL数据库，支持多轮对话
 * 实现LangChain4j的ChatMemoryStore接口
 */
@ApplicationScoped
public class DatabaseChatMemoryStore implements ChatMemoryStore {

    @Override
    @Transactional
    public List<ChatMessage> getMessages(Object memoryId) {
        String userId = memoryId.toString();

        // 从数据库读取聊天消息
        List<org.acme.entity.ChatMessage> entities = org.acme.entity.ChatMessage.findByUserId(userId);

        // 转换为LangChain4j的ChatMessage格式
        List<ChatMessage> messages = new ArrayList<>();
        for (org.acme.entity.ChatMessage entity : entities) {
            switch (entity.role) {
                case "user":
                    messages.add(new UserMessage(entity.content));
                    break;
                case "assistant":
                    messages.add(new AiMessage(entity.content));
                    break;
                case "system":
                    messages.add(new SystemMessage(entity.content));
                    break;
            }
        }
        return messages;
    }

    @Override
    @Transactional
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String userId = memoryId.toString();

        // 先删除该用户的所有消息
        org.acme.entity.ChatMessage.deleteByUserId(userId);

        // 重新保存所有消息
        int index = 0;
        for (ChatMessage message : messages) {
            String role = getRole(message);
            String content = getContent(message);

            org.acme.entity.ChatMessage entity = new org.acme.entity.ChatMessage();
            entity.userId = userId;
            entity.role = role;
            entity.content = content;
            entity.messageIndex = index++;
            entity.createdAt = System.currentTimeMillis();

            entity.persist();
        }
    }

    @Override
    @Transactional
    public void deleteMessages(Object memoryId) {
        String userId = memoryId.toString();
        org.acme.entity.ChatMessage.deleteByUserId(userId);
    }

    /**
     * 获取消息角色
     * @param message 聊天消息
     * @return 角色字符串
     */
    private String getRole(ChatMessage message) {
        if (message instanceof UserMessage) {
            return "user";
        } else if (message instanceof AiMessage) {
            return "assistant";
        } else if (message instanceof SystemMessage) {
            return "system";
        }
        return "unknown";
    }

    /**
     * 获取消息内容
     * @param message 聊天消息
     * @return 内容字符串
     */
    private String getContent(ChatMessage message) {
        if (message instanceof UserMessage) {
            return ((UserMessage) message).singleText();
        } else if (message instanceof AiMessage) {
            return ((AiMessage) message).text();
        } else if (message instanceof SystemMessage) {
            return ((SystemMessage) message).text();
        }
        return "";
    }
}
