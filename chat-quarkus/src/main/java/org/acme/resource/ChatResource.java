// 聊天资源类
// 提供与 AI 对话的 REST API，使用声明式 AI 服务实现流式输出
package org.acme.resource;

import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Multi;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import org.acme.service.ChatAiService;
import org.acme.store.DatabaseChatMemoryStore;
import org.jboss.logging.Logger;

import java.util.Map;

/**
 * AI 聊天资源类
 * 提供与 AI 对话的 REST API，支持流式输出和多轮对话
 * 聊天消息通过 DatabaseChatMemoryStore 自动持久化到数据库
 */
@Path("/chat")
@RolesAllowed("User")
public class ChatResource {

    private static final Logger LOG = Logger.getLogger(ChatResource.class);

    @Inject
    ChatAiService chatAiService;

    @Inject
    DatabaseChatMemoryStore chatMemoryStore;

    /**
     * 发送消息给 AI 并接收流式响应
     * 使用 Multi<String> 直接返回流式 token 流
     * 消息通过 DatabaseChatMemoryStore 自动持久化到数据库，支持多轮对话记忆
     * @param message 用户发送的消息内容
     * @param securityContext 安全上下文，用于获取当前用户信息
     * @return 流式响应的 Multi<String>
     */
    @POST
    @Path("/stream")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @Consumes(MediaType.TEXT_PLAIN)
    @Blocking
    public Multi<String> chatStream(String message, @Context SecurityContext securityContext) {
        String userId = getCurrentUserId(securityContext);
        if (userId == null) {
            return Multi.createFrom().failure(new WebApplicationException("未认证", Response.Status.UNAUTHORIZED));
        }

        LOG.infof("用户 %s 发送消息: %s", userId, message);

        // 调用声明式 AI 服务，返回流式响应
        // DatabaseChatMemoryStore 会自动处理消息的加载和持久化
        return chatAiService.chat(userId, message)
                .onFailure().invoke(error -> 
                    LOG.errorf(error, "用户 %s 的对话出错", userId)
                );
    }

    /**
     * 清除当前用户的对话历史
     * @param securityContext 安全上下文
     * @return 操作结果
     */
    @POST
    @Path("/clear")
    @Produces(MediaType.APPLICATION_JSON)
    @Transactional
    public Response clearHistory(@Context SecurityContext securityContext) {
        String userId = getCurrentUserId(securityContext);
        if (userId == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "未认证"))
                    .build();
        }

        LOG.infof("用户 %s 请求清除对话历史", userId);
        
        // 通过 DatabaseChatMemoryStore 删除该用户的所有聊天消息
        chatMemoryStore.deleteMessages(userId);
        
        return Response.ok(Map.of("message", "对话历史已清除")).build();
    }

    /**
     * 获取当前用户 ID
     * @param securityContext 安全上下文
     * @return 用户 ID 字符串，如果未认证则返回 null
     */
    private String getCurrentUserId(SecurityContext securityContext) {
        if (securityContext.getUserPrincipal() != null) {
            return securityContext.getUserPrincipal().getName();
        }
        return null;
    }
}
