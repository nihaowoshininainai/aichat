// 认证资源类
// 提供用户登录、注册等认证相关功能
package org.acme.resource;

import io.smallrye.common.annotation.NonBlocking;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.dto.AuthResponse;
import org.acme.dto.LoginRequest;
import org.acme.dto.RegisterRequest;
import org.acme.entity.User;
import org.acme.service.AuthService;
import org.jboss.logging.Logger;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    private static final Logger LOG = Logger.getLogger(AuthResource.class);

    @Inject
    AuthService authService;

    /**
     * 用户注册接口
     * @param request 包含用户名、密码和可选昵称的注册请求对象
     * @return 注册成功返回 200 和用户信息，失败返回 400 错误信息
     */
    @POST
    @Path("/register")
    @Transactional
    public Response register(RegisterRequest request) {
        // 验证输入
        if (request.username == null || request.username.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("用户名不能为空"))
                    .build();
        }

        if (request.password == null || request.password.length() < 6) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("密码长度不能少于 6 位"))
                    .build();
        }

        // 执行注册
        boolean success = authService.register(request.username, request.password, request.nickname);
        if (!success) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("用户名已存在"))
                    .build();
        }

        // 注册成功后自动登录
        String token = authService.login(request.username, request.password);
        User user = User.findByUsername(request.username);

        return Response.ok(new AuthResponse(token, user.id, user.username, user.nickname)).build();
    }

    /**
     * 用户登录接口
     * @param request 包含用户名和密码的登录请求对象
     * @return 登录成功返回 200 和 JWT token，失败返回 401 错误信息
     */
    @POST
    @Path("/login")
    @Transactional
    public Response login(LoginRequest request) {
        // 验证输入
        if (request.username == null || request.password == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("用户名和密码不能为空"))
                    .build();
        }

        // 执行登录
        String token = authService.login(request.username, request.password);
        if (token == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponse("用户名或密码错误"))
                    .build();
        }

        User user = User.findByUsername(request.username);
        return Response.ok(new AuthResponse(token, user.id, user.username, user.nickname)).build();
    }

    // 错误响应 DTO
    static class ErrorResponse {
        public String message;

        public ErrorResponse(String message) {
            this.message = message;
        }
    }
}
