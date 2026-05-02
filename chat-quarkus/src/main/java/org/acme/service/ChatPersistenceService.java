// 聊天消息持久化服务
// 负责将聊天消息保存到数据库
package org.acme.service;

import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.acme.entity.ChatMessage;

import java.util.List;

/**
 * 聊天消息持久化服务
 * 提供将聊天消息保存到数据库的功能
 */
@ApplicationScoped
public class ChatPersistenceService {

    /**
     * 保存用户消息到数据库（异步版本）
     * @param userId 用户ID
     * @param content 消息内容
     * @return Uni<Void> 异步操作结果
     */
    public Uni<Void> saveUserMessageAsync(String userId, String content) {
        return Uni.createFrom().voidItem().onItem().invoke(() -> saveUserMessage(userId, content));
    }

    /**
     * 保存用户消息到数据库
     * @param userId 用户ID
     * @param content 消息内容
     */
    @Transactional
    public void saveUserMessage(String userId, String content) {
        Integer maxIndex = ChatMessage.findMaxIndexByUserId(userId);
        int newIndex = (maxIndex == null) ? 0 : maxIndex + 1;

        ChatMessage message = new ChatMessage();
        message.userId = userId;
        message.role = "user";
        message.content = content;
        message.messageIndex = newIndex;
        message.createdAt = System.currentTimeMillis();
        message.persist();
    }

    /**
     * 保存AI回复到数据库（异步版本）
     * @param userId 用户ID
     * @param content AI回复内容
     * @return Uni<Void> 异步操作结果
     */
    public Uni<Void> saveAssistantMessageAsync(String userId, String content) {
        return Uni.createFrom().voidItem().onItem().invoke(() -> saveAssistantMessage(userId, content));
    }

    /**
     * 保存AI回复到数据库
     * @param userId 用户ID
     * @param content AI回复内容
     */
    @Transactional
    public void saveAssistantMessage(String userId, String content) {
        Integer maxIndex = ChatMessage.findMaxIndexByUserId(userId);
        int newIndex = (maxIndex == null) ? 0 : maxIndex + 1;

        ChatMessage message = new ChatMessage();
        message.userId = userId;
        message.role = "assistant";
        message.content = content;
        message.messageIndex = newIndex;
        message.createdAt = System.currentTimeMillis();
        message.persist();
    }

    /**
     * 获取用户的聊天历史
     * @param userId 用户ID
     * @return 用户的聊天消息列表
     */
    public List<ChatMessage> getChatHistory(String userId) {
        return ChatMessage.findByUserId(userId);
    }

    /**
     * 清除用户的聊天历史
     * @param userId 用户ID
     * @return 删除的消息数量
     */
    @Transactional
    public long clearChatHistory(String userId) {
        return ChatMessage.deleteByUserId(userId);
    }
}
