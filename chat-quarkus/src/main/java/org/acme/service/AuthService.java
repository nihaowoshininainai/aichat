// 认证服务类
// 处理用户注册、登录和 JWT token 生成
package org.acme.service;

import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.acme.entity.User;
import org.jboss.logging.Logger;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;

@ApplicationScoped
public class AuthService {

    private static final Logger LOG = Logger.getLogger(AuthService.class);

    @Inject
    org.eclipse.microprofile.config.inject.ConfigProperty config;

    /**
     * 用户注册
     * @param username 用户名
     * @param password 密码
     * @param nickname 昵称
     * @return 注册成功返回 true，用户名已存在返回 false
     */
    @Transactional
    public boolean register(String username, String password, String nickname) {
        // 检查用户名是否已存在
        if (User.existsByUsername(username)) {
            LOG.warnf("用户名已存在: %s", username);
            return false;
        }

        // 创建新用户
        User user = new User();
        user.username = username;
        user.password = hashPassword(password);
        user.nickname = nickname != null ? nickname : username;
        user.createdAt = System.currentTimeMillis();
        user.persist();

        LOG.infof("用户注册成功: %s", username);
        return true;
    }

    /**
     * 用户登录
     * @param username 用户名
     * @param password 密码
     * @return 登录成功返回 JWT token，失败返回 null
     */
    @Transactional
    public String login(String username, String password) {
        User user = User.findByUsername(username);
        if (user == null) {
            LOG.warnf("用户不存在: %s", username);
            return null;
        }

        // 验证密码
        String hashedInput = hashPassword(password);
        if (!hashedInput.equals(user.password)) {
            LOG.warnf("密码错误: %s", username);
            return null;
        }

        // 生成 JWT token
        String token = generateToken(user);
        LOG.infof("用户登录成功: %s", username);
        return token;
    }

    /**
     * 生成 JWT token
     * @param user 用户实体
     * @return JWT token 字符串
     */
    private String generateToken(User user) {
        Instant now = Instant.now();
        long expiresIn = 86400;

        return Jwt.preferredUserName(user.username)
                .claim("userId", user.id)
                .claim("nickname", user.nickname)
                .issuer("aichat-issuer")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiresIn))
                .groups(java.util.Set.of("User"))
                .sign();
    }

    /**
     * 对密码进行 SHA-256 哈希处理
     * @param password 原始密码
     * @return 哈希后的密码字符串
     */
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("密码哈希算法不存在", e);
        }
    }
}
