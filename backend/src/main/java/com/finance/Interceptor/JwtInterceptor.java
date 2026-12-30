package com.finance.Interceptor;

import com.finance.utils.JwtUtil;
import com.finance.utils.UserContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 登录认证拦截器
 *
 * <p>同时兼容 Postman 的两种常见传参方式：
 * 1. Auth -> Bearer Token：请求头为 {@code Authorization: Bearer <token>}
 * 2. Headers 手动填写：请求头为 {@code Authorization: <token>}
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\",\"data\":null}");
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {

        //如果是用的浏览器，浏览器会先发一个OPTION预检请求（快与）

        // 1. 取 Authorization 请求头
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || authHeader.trim().isEmpty()) {
            writeUnauthorized(response, "请先登录（缺少 Authorization Token）");
            return false;
        }

        // 2. 兼容 "Bearer <token>" 和纯 "<token>" 两种格式，方便postman的测试
        String token = authHeader.trim();
        if (token.startsWith("Bearer ") || token.startsWith("bearer ")) {
            token = token.substring(7).trim();
        }

        if (token.isEmpty()) {
            writeUnauthorized(response, "Token 不能为空");
            return false;
        }

        // 3. 解析 Token 并把 userId 存入当前线程 UserContext
        try {
            Claims claims = jwtUtil.parseToken(token);
            Long userId = Long.valueOf(claims.getSubject());
            UserContext.setUserId(userId);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            writeUnauthorized(response, "Token 无效或已过期");
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) {
        // 4. 请求完全结束（无论正常还是抛异常），清理当前线程防止线程池复用串号
        UserContext.clear();
    }
}
