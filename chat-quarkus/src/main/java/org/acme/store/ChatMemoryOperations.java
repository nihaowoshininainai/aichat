// 聊天记忆操作类
// 封装数据库事务操作，用于 LangChain4j 聊天记忆持久化
package org.acme.store;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * 聊天记忆操作类
 * 提供事务性的数据库操作，用于读写聊天消息
 */
@ApplicationScoped
public class ChatMemoryOperations {

    private static final Logger LOG = Logger.getLogger(ChatMemoryOperations.class);

    /**
     * 获取用户的聊天消息
     * @param userId 用户ID
     * @return 聊天消息列表
     */
    @Transactional
    public List<ChatMessage> getMessages(String userId) {
        LOG.infof("加载用户 %s 的聊天消息", userId);
        List<org.acme.entity.ChatMessage> entities = org.acme.entity.ChatMessage.findByUserId(userId);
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
            }
        }
        return messages;
    }

    /**
     * 更新用户的聊天消息
     * @param userId 用户ID
     * @param messages 新的消息列表
     */
    @Transactional
    public void updateMessages(String userId, List<ChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            LOG.warnf("收到空消息列表，跳过保存", userId);
            return;
        }
        
        LOG.infof("保存用户 %s 的 %d 条聊天消息", userId, messages.size());
        org.acme.entity.ChatMessage.deleteByUserId(userId);
        int index = 0;
        for (ChatMessage message : messages) {
            String role = getRole(message);
            String content = getContent(message);
            LOG.infof("  保存消息 [%d]: role=%s, content=%s", index, role, content.substring(0, Math.min(50, content.length())));
            org.acme.entity.ChatMessage entity = new org.acme.entity.ChatMessage();
            entity.userId = userId;
            entity.role = role;
            entity.content = content;
            entity.messageIndex = index++;
            entity.createdAt = System.currentTimeMillis();
            entity.persist();
        }
        LOG.infof("消息保存完成");
    }

    /**
     * 删除用户的聊天消息
     * 注意：在流式响应场景下，LangChain4j 可能会在响应结束后调用此方法清理内存
     * 但我们希望保留数据库中的消息，所以这里不做任何操作
     * @param userId 用户ID
     */
    @Transactional
    public void deleteMessages(String userId) {
        LOG.warnf("忽略 deleteMessages 调用，保留用户 %s 的聊天消息（防止流式响应后数据被清理）", userId);
        // 不执行删除操作，保留数据库中的消息
    }

    /**
     * 获取消息角色
     */
    private String getRole(ChatMessage message) {
        if (message instanceof UserMessage) {
            return "user";
        } else if (message instanceof AiMessage) {
            return "assistant";
        }
        return "unknown";
    }

    /**
     * 获取消息内容
     */
    private String getContent(ChatMessage message) {
        if (message instanceof UserMessage) {
            return ((UserMessage) message).singleText();
        } else if (message instanceof AiMessage) {
            return ((AiMessage) message).text();
        }
        return "";
    }
}
