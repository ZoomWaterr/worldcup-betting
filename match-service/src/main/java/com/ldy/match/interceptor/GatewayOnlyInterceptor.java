package com.ldy.match.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class GatewayOnlyInterceptor implements HandlerInterceptor {

    private static final String GATEWAY_HEADER = "X-Gateway-Request";
    private static final String GATEWAY_HEADER_VALUE = "worldcup-gateway";
    private static final String INTERNAL_HEADER = "X-Internal-Service";
    private static final String INTERNAL_HEADER_VALUE = "worldcup-internal";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (GATEWAY_HEADER_VALUE.equals(request.getHeader(GATEWAY_HEADER))
                || INTERNAL_HEADER_VALUE.equals(request.getHeader(INTERNAL_HEADER))) {
            return true;
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":403,\"message\":\"请通过网关访问服务\"}");
        return false;
    }
}
