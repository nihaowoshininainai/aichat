// 认证响应 DTO
// 包含 token、用户 ID 和昵称
package org.acme.dto;

public class AuthResponse {
    public String token;
    public Long userId;
    public String username;
    public String nickname;

    public AuthResponse() {}

    public AuthResponse(String token, Long userId, String username, String nickname) {
        this.token = token;
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
    }
}
