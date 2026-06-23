package com.ldy.match.client;

import com.ldy.common.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "user-service", fallback = UserServiceClientFallback.class)
public interface UserServiceClient {

    @GetMapping("/user/{userId}")
    Result<Map<String, Object>> getUser(@PathVariable("userId") Long userId);

    @PutMapping("/user/points/add")
    Result<Void> addPoints(@RequestBody Map<String, Object> body);
}
