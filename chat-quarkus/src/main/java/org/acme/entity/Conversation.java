// 会话实体类
// 用于存储用户的会话信息，一个用户可以有多个独立会话
package org.acme.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.util.List;

/**
 * 会话实体类
 * 存储用户的会话记录，每个会话有独立的标题和消息历史
 */
@Entity
@Table(name = "conversations", indexes = {
    @Index(name = "idx_conv_user_id", columnList = "userId"),
    @Index(name = "idx_conv_updated_at", columnList = "updated_at")
})
public class Conversation extends PanacheEntity {

    // 用户ID，标识会话属于哪个用户
    @Column(nullable = false)
    public String userId;

    // 会话标题，默认"新对话"
    @Column(nullable = false, length = 100)
    public String title;

    // 创建时间戳
    @Column(name = "created_at", nullable = false)
    public Long createdAt;

    // 最后更新时间戳
    @Column(name = "updated_at", nullable = false)
    public Long updatedAt;

    /**
     * 根据用户ID查找所有会话，按更新时间降序
     * @param userId 用户ID
     * @return 该用户的会话列表
     */
    public static List<Conversation> findByUserId(String userId) {
        return find("userId = ?1 ORDER BY updatedAt DESC", userId).list();
    }

    /**
     * 根据用户ID和会话ID查找会话
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @return 会话对象，如果不存在则返回 null
     */
    public static Conversation findByUserIdAndId(String userId, Long conversationId) {
        return find("userId = ?1 AND id = ?2", userId, conversationId).firstResult();
    }

    /**
     * 删除指定用户的所有会话
     * @param userId 用户ID
     * @return 删除的会话数量
     */
    public static long deleteByUserId(String userId) {
        return delete("userId = ?1", userId);
    }
}
