package com.ldy.gateway.config;

import org.springframework.cloud.gateway.filter.factory.DedupeResponseHeaderGatewayFilterFactory;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SseRouteConfig {

    /**
     * SSE-long-connection route — disables buffering so events stream
     * to the browser in real time.  Declarative routes in Nacos cannot
     * set per-route response buffering in Spring Cloud 2021.x, so we
     * define this one programmatically.
     */
    @Bean
    public RouteLocator sseRoute(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("match-service-sse", r -> r
                        .path("/sse/**")
                        .filters(f -> f
                                .dedupeResponseHeader(
                                        "Access-Control-Allow-Origin",
                                        "Access-Control-Allow-Credentials",
                                        DedupeResponseHeaderGatewayFilterFactory.Strategy.RETAIN_FIRST)
                                .filter((exchange, chain) -> {
                                    // Disable any upstream buffering on the response
                                    exchange.getResponse().beforeCommit(() -> {
                                        exchange.getResponse().getHeaders()
                                                .set("X-Accel-Buffering", "no");
                                        exchange.getResponse().getHeaders()
                                                .setCacheControl("no-cache");
                                        return reactor.core.publisher.Mono.empty();
                                    });
                                    return chain.filter(exchange);
                                }))
                        .uri("lb://match-service"))
                .build();
    }
}
