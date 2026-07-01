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

    private static final String GATEWAY_HEADER = "X-Gateway-Request";
    private static final String GATEWAY_HEADER_VALUE = "worldcup-gateway";
    private static final String INTERNAL_HEADER = "X-Internal-Service";
    private static final String INTERNAL_HEADER_VALUE = "worldcup-internal";

    private static final Set<String> WHITELIST = Set.of(
            "/user/register",
            "/user/login",
            "/user/points/add",
            "/user/rank"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!isTrustedEntry(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"message\":\"请通过网关访问服务\"}");
            return false;
        }

        String path = request.getRequestURI();

        if (WHITELIST.contains(path)) {
            return true;
        }

        if ("GET".equalsIgnoreCase(request.getMethod())) {
            Map<?, ?> uriVars = (Map<?, ?>) request.getAttribute(
                    HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            if (uriVars != null && uriVars.containsKey("userId")) {
                return true;
            }
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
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
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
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

    private boolean isTrustedEntry(HttpServletRequest request) {
        return GATEWAY_HEADER_VALUE.equals(request.getHeader(GATEWAY_HEADER))
                || INTERNAL_HEADER_VALUE.equals(request.getHeader(INTERNAL_HEADER));
    }
}
