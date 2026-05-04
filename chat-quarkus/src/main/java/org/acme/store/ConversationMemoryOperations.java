// 会话级聊天记忆操作类
// 封装数据库事务操作，按会话ID读写聊天消息
package org.acme.store;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * 会话级聊天记忆操作类
 * 提供按会话ID隔离的事务性数据库操作
 */
@ApplicationScoped
public class ConversationMemoryOperations {

    private static final Logger LOG = Logger.getLogger(ConversationMemoryOperations.class);

    /**
     * 获取指定会话的聊天消息
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @return 聊天消息列表
     */
    @Transactional
    public List<ChatMessage> getMessages(String userId, Long conversationId) {
        LOG.infof("加载用户 %s 会话 %d 的聊天消息", userId, conversationId);
        List<org.acme.entity.ChatMessage> entities = 
            org.acme.entity.ChatMessage.findByUserIdAndConversationId(userId, conversationId);
        LOG.infof("从数据库加载了 %d 条消息", entities.size());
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
                default:
                    LOG.warnf("跳过未知角色消息: %s", entity.role);
                    break;
            }
        }
        LOG.infof("转换了 %d 条有效消息", messages.size());
        return messages;
    }

    /**
     * 更新指定会话的聊天消息
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param messages 新的消息列表
     */
    @Transactional
    public void updateMessages(String userId, Long conversationId, List<ChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            LOG.warnf("收到空消息列表，跳过保存 userId=%s conversationId=%d", userId, conversationId);
            return;
        }
        
        // 检查消息列表是否完整（最后一条应该是AI消息）
        ChatMessage lastMessage = messages.get(messages.size() - 1);
        boolean isComplete = lastMessage instanceof AiMessage;
        
        if (!isComplete) {
            LOG.infof("收到不完整消息列表（最后一条不是AI回复），跳过保存 userId=%s conversationId=%d 消息数=%d", 
                userId, conversationId, messages.size());
            return;
        }
        
        LOG.infof("保存用户 %s 会话 %d 的 %d 条完整聊天消息", userId, conversationId, messages.size());
        org.acme.entity.ChatMessage.deleteByUserIdAndConversationId(userId, conversationId);
        int index = 0;
        for (ChatMessage message : messages) {
            String role = getRole(message);
            String content = getContent(message);
            if ("unknown".equals(role)) {
                LOG.warnf("  跳过未知角色消息 [index=%d]", index);
                index++;
                continue;
            }
            LOG.infof("  保存消息 [%d]: role=%s content_length=%d", index, role, content.length());
            org.acme.entity.ChatMessage entity = new org.acme.entity.ChatMessage();
            entity.userId = userId;
            entity.conversationId = conversationId;
            entity.role = role;
            entity.content = content;
            entity.messageIndex = index++;
            entity.createdAt = System.currentTimeMillis();
            entity.persist();
        }
        LOG.infof("消息保存完成");
    }

    /**
     * 删除指定会话的聊天消息
     * @param userId 用户ID
     * @param conversationId 会话ID
     */
    @Transactional
    public void deleteMessages(String userId, Long conversationId) {
        LOG.infof("忽略删除用户 %s 会话 %d 的聊天消息（保留数据）", userId, conversationId);
    }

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
