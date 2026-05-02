// 用户实体类
// 用于存储用户信息和密码，与数据库 users 表映射
package org.acme.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User extends PanacheEntity {
    
    // 用户名，唯一标识
    @Column(unique = true, nullable = false, length = 50)
    public String username;
    
    // 密码（加密存储）
    @Column(nullable = false)
    public String password;
    
    // 用户昵称
    @Column(length = 100)
    public String nickname;
    
    // 创建时间
    @Column(name = "created_at")
    public Long createdAt;
    
    /**
     * 根据用户名查找用户
     * @param username 用户名
     * @return 找到的用户，如果未找到则返回 null
     */
    public static User findByUsername(String username) {
        return find("username", username).firstResult();
    }
    
    /**
     * 检查用户名是否已存在
     * @param username 用户名
     * @return 如果用户名已存在返回 true，否则返回 false
     */
    public static boolean existsByUsername(String username) {
        return count("username", username) > 0;
    }
}
