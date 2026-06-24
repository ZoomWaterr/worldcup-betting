package com.ldy.match.controller;

import com.ldy.match.service.LiveSseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;

@RestController
public class LiveSseController {

    @Resource
    private LiveSseService liveSseService;

    @GetMapping("/sse/live")
    public SseEmitter stream() {
        return liveSseService.subscribe();
    }
}
