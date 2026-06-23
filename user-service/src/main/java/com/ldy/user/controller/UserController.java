package com.ldy.user.controller;

import com.ldy.common.context.UserContext;
import com.ldy.user.service.UserService;
import com.ldy.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        return userService.register(body.get("username"), body.get("password"));
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return userService.login(body.get("username"), body.get("password"));
    }

    @GetMapping("/rank")
    public Result<?> getRank() {
        return userService.getRank();
    }

    @PutMapping("/points/add")
    public Result<?> addPoints(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(body.get("userId").toString());
        Integer delta = Integer.valueOf(body.get("delta").toString());
        return userService.addPoints(userId, delta);
    }

    @GetMapping("/{userId}")
    public Result<?> getUserById(@PathVariable Long userId) {
        return userService.getUserById(userId);
    }

    @GetMapping("/history")
    public Result<?> getHistory() {
        Long userId = UserContext.get();
        return userService.getHistory(userId);
    }
}
