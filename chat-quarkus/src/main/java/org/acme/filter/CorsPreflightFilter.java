// CORS预检请求过滤器
// 处理OPTIONS预检请求，确保跨域请求正常工作
package org.acme.filter;

import jakarta.annotation.Priority;
import jakarta.ws.rs.OPTIONS;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;

/**
 * CORS预检请求过滤器
 * 拦截OPTIONS预检请求并直接返回响应，避免后续处理
 */
@Provider
@Priority(1)
public class CorsPreflightFilter implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        // 只处理OPTIONS预检请求
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            String origin = requestContext.getHeaderString("Origin");
            
            // 允许本地开发的前端访问
            if (origin != null && (origin.contains("localhost") || origin.contains("127.0.0.1"))) {
                requestContext.abortWith(
                    Response.ok()
                        .header("Access-Control-Allow-Origin", origin)
                        .header("Access-Control-Allow-Credentials", "true")
                        .header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS, PATCH")
                        .header("Access-Control-Allow-Headers", "accept, authorization, content-type, x-requested-with, origin")
                        .header("Access-Control-Expose-Headers", "authorization, content-type")
                        .header("Access-Control-Max-Age", "86400")
                        .build()
                );
            }
        }
    }
}
