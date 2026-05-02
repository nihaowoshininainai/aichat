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
import org.acme.service.ChatPersistenceService;
import org.jboss.logging.Logger;

import java.util.Map;

/**
 * AI 聊天资源类
 * 提供与 AI 对话的 REST API，支持流式输出和多轮对话
 * 聊天消息持久化到数据库
 */
@Path("/chat")
@RolesAllowed("User")
public class ChatResource {

    private static final Logger LOG = Logger.getLogger(ChatResource.class);

    @Inject
    ChatAiService chatAiService;

    @Inject
    ChatPersistenceService chatPersistenceService;

    /**
     * 发送消息给 AI 并接收流式响应
     * 使用 Multi<String> 直接返回流式 token 流
     * 消息会持久化到数据库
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

        // 保存用户消息到数据库
        chatPersistenceService.saveUserMessage(userId, message);

        // 创建可变StringBuilder用于累积AI的完整回复
        final StringBuilder[] responseBuilder = new StringBuilder[1];
        responseBuilder[0] = new StringBuilder();

        // 调用声明式 AI 服务，返回流式响应
        return chatAiService.chat(userId, message)
                .onItem().invoke(token -> responseBuilder[0].append(token))
                .onCompletion().invoke(() -> {
                    // 流式输出完成后保存AI回复到数据库
                    String fullResponse = responseBuilder[0].toString();
                    if (!fullResponse.isEmpty()) {
                        LOG.infof("用户 %s 的对话完成，回复长度: %d", userId, fullResponse.length());
                        chatPersistenceService.saveAssistantMessage(userId, fullResponse);
                    }
                })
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
        
        // 从数据库删除该用户的所有聊天消息
        long deleted = chatPersistenceService.clearChatHistory(userId);
        LOG.infof("已删除用户 %s 的 %d 条聊天消息", userId, deleted);
        
        return Response.ok(Map.of("message", "对话历史已清除", "deleted", deleted)).build();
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
