// CORS跨域过滤器
// 处理跨域请求，允许前端访问后端API
package org.acme.filter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;

/**
 * CORS跨域过滤器
 * 处理所有HTTP请求的跨域资源共享，确保前端可以访问后端API
 */
@Provider
public class CorsFilter implements ContainerResponseFilter {

    @Override
    public void filter(ContainerRequestContext requestContext, 
                      ContainerResponseContext responseContext) throws IOException {
        // 获取请求来源
        String origin = requestContext.getHeaderString("Origin");
        
        // 允许本地开发的前端访问
        if (origin != null && (origin.contains("localhost") || origin.contains("127.0.0.1"))) {
            responseContext.getHeaders().putSingle("Access-Control-Allow-Origin", origin);
            responseContext.getHeaders().putSingle("Access-Control-Allow-Credentials", "true");
            responseContext.getHeaders().putSingle("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS, PATCH");
            responseContext.getHeaders().putSingle("Access-Control-Allow-Headers", "accept, authorization, content-type, x-requested-with, origin");
            responseContext.getHeaders().putSingle("Access-Control-Expose-Headers", "authorization, content-type");
            responseContext.getHeaders().putSingle("Access-Control-Max-Age", "86400");
        }
    }
}
