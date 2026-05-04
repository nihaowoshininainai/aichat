// 会话管理资源类
// 提供会话的创建、列表、删除、重命名等 REST API
package org.acme.resource;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import org.acme.entity.Conversation;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.Map;

/**
 * 会话管理资源类
 * 提供用户会话的 CRUD 操作
 */
@Path("/conversations")
@RolesAllowed("User")
public class ConversationResource {

    private static final Logger LOG = Logger.getLogger(ConversationResource.class);

    /**
     * 获取当前用户的会话列表
     * @param securityContext 安全上下文
     * @return 会话列表
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listConversations(@Context SecurityContext securityContext) {
        String userId = getCurrentUserId(securityContext);
        if (userId == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "未认证"))
                    .build();
        }

        List<Conversation> conversations = Conversation.findByUserId(userId);
        return Response.ok(conversations).build();
    }

    /**
     * 创建新会话
     * @param requestBody 请求体，包含 title（可选）
     * @param securityContext 安全上下文
     * @return 创建的会话对象
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Transactional
    public Response createConversation(Map<String, String> requestBody, @Context SecurityContext securityContext) {
        String userId = getCurrentUserId(securityContext);
        if (userId == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "未认证"))
                    .build();
        }

        String title = requestBody != null && requestBody.containsKey("title") 
                ? requestBody.get("title") 
                : "新对话";

        long now = System.currentTimeMillis();
        Conversation conversation = new Conversation();
        conversation.userId = userId;
        conversation.title = title;
        conversation.createdAt = now;
        conversation.updatedAt = now;
        conversation.persist();

        LOG.infof("用户 %s 创建了新会话: %s (ID: %d)", userId, title, conversation.id);
        return Response.status(Response.Status.CREATED).entity(conversation).build();
    }

    /**
     * 删除指定会话
     * @param conversationId 会话ID
     * @param securityContext 安全上下文
     * @return 操作结果
     */
    @DELETE
    @Path("/{conversationId}")
    @Produces(MediaType.APPLICATION_JSON)
    @Transactional
    public Response deleteConversation(@PathParam("conversationId") Long conversationId, 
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

        // 删除会话记录
        conversation.delete();
        
        // 删除该会话的所有聊天消息
        org.acme.entity.ChatMessage.deleteByUserIdAndConversationId(userId, conversationId);

        LOG.infof("用户 %s 删除了会话 %d", userId, conversationId);
        return Response.ok(Map.of("message", "会话已删除")).build();
    }

    /**
     * 重命名会话
     * @param conversationId 会话ID
     * @param requestBody 请求体，包含 title
     * @param securityContext 安全上下文
     * @return 更新后的会话对象
     */
    @PUT
    @Path("/{conversationId}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Transactional
    public Response renameConversation(@PathParam("conversationId") Long conversationId,
                                        Map<String, String> requestBody,
                                        @Context SecurityContext securityContext) {
        String userId = getCurrentUserId(securityContext);
        if (userId == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "未认证"))
                    .build();
        }

        Conversation conversation = Conversation.findByUserIdAndId(userId, conversationId);
        if (conversation == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "会话不存在"))
                    .build();
        }

        if (requestBody != null && requestBody.containsKey("title")) {
            conversation.title = requestBody.get("title");
            conversation.updatedAt = System.currentTimeMillis();
            conversation.persist();
        }

        return Response.ok(conversation).build();
    }

    private String getCurrentUserId(SecurityContext securityContext) {
        if (securityContext.getUserPrincipal() != null) {
            return securityContext.getUserPrincipal().getName();
        }
        return null;
    }
}
