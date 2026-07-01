package com.ldy.gateway.filter;

import com.ldy.common.util.JwtUtil;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class GlobalAuthFilter implements GlobalFilter, Ordered {

    public static final String GATEWAY_HEADER = "X-Gateway-Request";
    public static final String GATEWAY_HEADER_VALUE = "worldcup-gateway";

    private static final Set<String> WHITE_LIST = Set.of(
            "/user/register",
            "/user/login",
            "/user/rank",
            "/match/list",
            "/match/predict"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (WHITE_LIST.contains(path) || path.startsWith("/worldcup/") || path.startsWith("/sse/")) {
            return chain.filter(withGatewayHeader(exchange, request));
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        String token = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }

        if (token == null || token.isEmpty()) {
            return writeUnauthorized(exchange, "请先登录");
        }

        if (JwtUtil.isExpired(token)) {
            return writeUnauthorized(exchange, "登录已过期");
        }

        Long userId = JwtUtil.getUserId(token);
        ServerHttpRequest mutatedRequest = request.mutate()
                .header(GATEWAY_HEADER, GATEWAY_HEADER_VALUE)
                .header("X-User-Id", String.valueOf(userId))
                .build();
        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();

        return chain.filter(mutatedExchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private ServerWebExchange withGatewayHeader(ServerWebExchange exchange, ServerHttpRequest request) {
        ServerHttpRequest mutatedRequest = request.mutate()
                .header(GATEWAY_HEADER, GATEWAY_HEADER_VALUE)
                .build();
        return exchange.mutate().request(mutatedRequest).build();
    }

    private Mono<Void> writeUnauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.valueOf("application/json;charset=UTF-8"));

        String body = "{\"code\":401,\"message\":\"" + message + "\"}";
        DataBuffer buffer = response.bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }
}
