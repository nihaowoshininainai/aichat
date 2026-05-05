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
import org.acme.entity.Conversation;
import org.acme.entity.ChatMessage;
import org.acme.service.ChatAiService;
import org.acme.store.ConversationChatMemoryStore;
import org.jboss.logging.Logger;

import java.util.Map;
import java.util.HashMap;
import java.util.List;

/**
 * AI 聊天资源类
 * 提供与 AI 对话的 REST API，支持流式输出和多轮对话
 * 聊天消息通过 ConversationChatMemoryStore 自动持久化到数据库
 */
@Path("/chat")
@RolesAllowed("User")
public class ChatResource {

    private static final Logger LOG = Logger.getLogger(ChatResource.class);

    @Inject
    ChatAiService chatAiService;

    @Inject
    ConversationChatMemoryStore chatMemoryStore;

    /**
     * 发送消息给 AI 并接收流式响应
     * 使用 Multi<String> 直接返回流式 token 流
     * 消息通过 ConversationChatMemoryStore 自动持久化到数据库，支持多轮对话记忆
     * @param message 用户发送的消息内容
     * @param securityContext 安全上下文，用于获取当前用户信息
     * @return 流式响应的 Multi<String>
     */
    @POST
    @Path("/stream/{conversationId}")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @Consumes(MediaType.TEXT_PLAIN)
    @Blocking
    public Multi<String> chatStream(String message,
                                     @PathParam("conversationId") Long conversationId,
                                     @Context SecurityContext securityContext) {
        String userId = getCurrentUserId(securityContext);
        if (userId == null) {
            return Multi.createFrom().failure(new WebApplicationException("未认证", Response.Status.UNAUTHORIZED));
        }

        // 验证会话属于当前用户
        Conversation conversation = Conversation.findByUserIdAndId(userId, conversationId);
        if (conversation == null) {
            return Multi.createFrom().failure(new WebApplicationException("会话不存在", Response.Status.NOT_FOUND));
        }

        // 更新会话时间
        conversation.updatedAt = System.currentTimeMillis();
        conversation.persist();

        // 构建 memoryId，格式为 "userId:conversationId"
        String memoryId = ConversationChatMemoryStore.buildMemoryId(userId, conversationId);

        LOG.infof("用户 %s 在会话 %d 发送消息: %s", userId, conversationId, message);
        
        // 调用声明式 AI 服务，返回流式响应
        return chatAiService.chat(memoryId, message)
                .onFailure().invoke(error -> 
                    LOG.errorf(error, "用户 %s 在会话 %d 的对话出错: %s", userId, conversationId, error.getMessage())
                );
    }

    /**
     * 清除指定会话的对话历史
     * @param conversationId 会话ID
     * @param securityContext 安全上下文
     * @return 操作结果
     */
    @POST
    @Path("/clear/{conversationId}")
    @Produces(MediaType.APPLICATION_JSON)
    @Transactional
    public Response clearHistory(@PathParam("conversationId") Long conversationId,
                                  @Context SecurityContext securityContext) {
        String userId = getCurrentUserId(securityContext);
        if (userId == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "未认证"))
                    .build();
        }

        // 验证会话属于当前用户
        Conversation conversation = Conversation.findByUserIdAndId(userId, conversationId);
        if (conversation == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "会话不存在"))
                    .build();
        }

        LOG.infof("用户 %s 请求清除会话 %d 的对话历史", userId, conversationId);
        
        // 删除该会话的所有聊天消息
        chatMemoryStore.deleteMessages(ConversationChatMemoryStore.buildMemoryId(userId, conversationId));
        org.acme.entity.ChatMessage.deleteByUserIdAndConversationId(userId, conversationId);
        
        return Response.ok(Map.of("message", "对话历史已清除")).build();
    }

    /**
     * 获取指定会话的历史消息列表
     * @param conversationId 会话ID
     * @param securityContext 安全上下文
     * @return 历史消息列表
     */
    @GET
    @Path("/history/{conversationId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getHistory(@PathParam("conversationId") Long conversationId,
                                @Context SecurityContext securityContext) {
        String userId = getCurrentUserId(securityContext);
        if (userId == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "未认证"))
                    .build();
        }

        // 验证会话属于当前用户
        Conversation conversation = Conversation.findByUserIdAndId(userId, conversationId);
        if (conversation == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "会话不存在"))
                    .build();
        }

        LOG.infof("用户 %s 获取会话 %d 的历史消息", userId, conversationId);
        
        // 从数据库查询该会话的所有消息
        List<ChatMessage> messages = ChatMessage.findByUserIdAndConversationId(userId, conversationId);
        
        return Response.ok(messages).build();
    }

    private String getCurrentUserId(SecurityContext securityContext) {
        if (securityContext.getUserPrincipal() != null) {
            return securityContext.getUserPrincipal().getName();
        }
        return null;
    }
}
