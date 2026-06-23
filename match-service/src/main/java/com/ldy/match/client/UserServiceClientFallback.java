package com.ldy.match.client;

import com.ldy.common.Result;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class UserServiceClientFallback implements UserServiceClient {

    @Override
    public Result<Map<String, Object>> getUser(Long userId) {
        return Result.error("UserService 不可用");
    }

    @Override
    public Result<Void> addPoints(Map<String, Object> body) {
        return Result.error("UserService 不可用");
    }
}
