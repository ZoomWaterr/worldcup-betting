package com.ldy.user.feign;

import com.ldy.common.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Collections;
import java.util.Map;

@FeignClient(name = "match-service", fallbackFactory = MatchServiceClientFallbackFactory.class)
public interface MatchServiceClient {

    @GetMapping("/bet/records/{userId}")
    Result<?> getBetRecords(@PathVariable("userId") Long userId);
}

class MatchServiceClientFallbackFactory implements org.springframework.cloud.openfeign.FallbackFactory<MatchServiceClient> {
    @Override
    public MatchServiceClient create(Throwable cause) {
        return userId -> Result.success(Collections.emptyList());
    }
}
