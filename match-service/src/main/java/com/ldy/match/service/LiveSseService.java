package com.ldy.match.service;

import com.ldy.match.common.LiveEvent;
import com.ldy.match.config.RabbitMqConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class LiveSseService {

    private static final Logger log = LoggerFactory.getLogger(LiveSseService.class);
    private static final long SSE_TIMEOUT = 10 * 60 * 1000L;

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));

        // Send initial connection event
        try {
            emitter.send(SseEmitter.event().name("connected").data("{\"type\":\"CONNECTED\"}"));
        } catch (IOException e) {
            emitters.remove(emitter);
        }

        return emitter;
    }

    @RabbitListener(queues = RabbitMqConfig.LIVE_QUEUE)
    public void onLiveEvent(LiveEvent event) {
        broadcast(event);
    }

    private void broadcast(LiveEvent event) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name(event.getType())
                        .data(event.getPayload()));
            } catch (IOException e) {
                emitters.remove(emitter);
            }
        }
    }

    /** Heartbeat every 30s to keep the connection alive */
    @Scheduled(fixedRate = 30_000)
    public void heartbeat() {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().comment("hb"));
            } catch (IOException e) {
                emitters.remove(emitter);
            }
        }
    }
}
