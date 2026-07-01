package com.ldy.match.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor internalServiceHeaderInterceptor() {
        return template -> template.header("X-Internal-Service", "worldcup-internal");
    }
}
