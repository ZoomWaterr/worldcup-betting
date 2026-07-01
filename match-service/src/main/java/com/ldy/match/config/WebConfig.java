package com.ldy.match.config;

import com.ldy.match.interceptor.GatewayOnlyInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final GatewayOnlyInterceptor gatewayOnlyInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(gatewayOnlyInterceptor)
                .addPathPatterns("/match/**", "/bet/**", "/worldcup/**", "/sse/**");
    }
}
