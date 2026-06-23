package com.ldy.user.interceptor;

import com.ldy.common.context.UserContext;
import com.ldy.common.util.JwtUtil;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Set;

@Component
public class UserAuthInterceptor implements HandlerInterceptor {

    private static final Set<String> WHITELIST = Set.of(
            "/user/register",
            "/user/login",
            "/user/points/add"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        String path = request.getRequestURI();

        // 白名单放行
        if (WHITELIST.contains(path)) {
            return true;
        }

        // GET /user/{userId} — Feign 内部调用直接放行
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            Map<?, ?> uriVars = (Map<?, ?>) request.getAttribute(
                    HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            if (uriVars != null && uriVars.containsKey("userId")) {
                return true;
            }
        }

        // 需要登录鉴权
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"请先登录\"}");
            return false;
        }

        try {
            String token = authHeader.substring(7);
            Long userId = JwtUtil.getUserId(token);
            UserContext.set(userId);
            return true;
        } catch (Exception e) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"token无效或已过期\"}");
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                 Object handler, Exception ex) {
        UserContext.remove();
    }
}
