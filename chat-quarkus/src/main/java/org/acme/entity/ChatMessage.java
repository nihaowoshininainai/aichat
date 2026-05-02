// 聊天消息实体类
// 用于持久化用户和 AI 的对话历史到数据库
package org.acme.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_messages", indexes = {
    @Index(name = "idx_user_id", columnList = "userId"),
    @Index(name = "idx_created_at", columnList = "createdAt")
})
public class ChatMessage extends PanacheEntity {

    // 用户 ID，用于区分不同用户的对话
    @Column(nullable = false)
    public String userId;

    // 消息角色：user（用户）或 assistant（AI）
    @Column(nullable = false, length = 20)
    public String role;

    // 消息内容
    @Column(nullable = false, columnDefinition = "TEXT")
    public String content;

    // 消息顺序，用于排序
    @Column(name = "message_order")
    public Integer messageOrder;

    // 创建时间戳
    @Column(name = "created_at")
    public Long createdAt;

    /**
     * 根据用户 ID 查找所有消息，按顺序排列
     * @param userId 用户 ID
     * @return 该用户的所有消息列表
     */
    public static java.util.List<ChatMessage> findByUserId(String userId) {
        return find("userId ORDER BY createdAt ASC, messageOrder ASC", userId).list();
    }

    /**
     * 根据用户 ID 删除所有消息
     * @param userId 用户 ID
     * @return 删除的消息数量
     */
    public static long deleteByUserId(String userId) {
        return delete("userId", userId);
    }

    /**
     * 获取用户最新消息的顺序号
     * @param userId 用户 ID
     * @return 最大顺序号，如果没有消息则返回 0
     */
    public static int getMaxOrder(String userId) {
        ChatMessage last = find("userId ORDER BY messageOrder DESC", userId).firstResult();
        return last != null ? last.messageOrder : 0;
    }
}
