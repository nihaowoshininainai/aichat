// 聊天消息实体类
// 用于存储用户的聊天消息，与数据库 chat_messages 表映射
package org.acme.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.util.List;
import java.util.Optional;

/**
 * 聊天消息实体类
 * 存储用户的聊天消息记录，支持按用户ID查询和删除
 */
@Entity
@Table(name = "chat_messages", indexes = {
    @Index(name = "idx_user_id", columnList = "userId")
})
public class ChatMessage extends PanacheEntity {

    // 用户ID，用于标识消息属于哪个用户
    @Column(nullable = false)
    public String userId;

    // 消息角色：user 或 assistant
    @Column(nullable = false, length = 20)
    public String role;

    // 消息内容
    @Column(nullable = false, columnDefinition = "TEXT")
    public String content;

    // 消息顺序索引，用于保持消息的顺序
    @Column(name = "message_index", nullable = false)
    public Integer messageIndex;

    // 创建时间戳
    @Column(name = "created_at")
    public Long createdAt;

    /**
     * 根据用户ID查找所有消息
     * @param userId 用户ID
     * @return 该用户的所有消息列表
     */
    public static List<ChatMessage> findByUserId(String userId) {
        return find("userId = ?1 ORDER BY messageIndex ASC", userId).list();
    }

    /**
     * 删除指定用户的所有消息
     * @param userId 用户ID
     * @return 删除的消息数量
     */
    public static long deleteByUserId(String userId) {
        return delete("userId = ?1", userId);
    }

    /**
     * 查找指定用户的最大消息索引
     * @param userId 用户ID
     * @return 最大索引值，如果没有消息则返回 null
     */
    public static Integer findMaxIndexByUserId(String userId) {
        Optional<ChatMessage> first = find("userId = ?1 ORDER BY messageIndex DESC", userId).firstResultOptional();
        return first.map(msg -> msg.messageIndex).orElse(null);
    }
}
