package br.com.polyanalyzer.infrastructure.adapter.web.dashboard;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class SseClientRegistry {
    private final List<SseEmitter> clients = new CopyOnWriteArrayList<>();

    public SseEmitter register() {
        // 0 = sem timeout
        SseEmitter emitter = new SseEmitter(0L);
        clients.add(emitter);
        emitter.onCompletion(() -> clients.remove(emitter));
        emitter.onTimeout(() -> clients.remove(emitter));
        emitter.onError(ex -> clients.remove(emitter));
        return emitter;
    }

    public void broadcast(SseEmitter.SseEventBuilder event) {
        for (SseEmitter client : clients) {
            try {
                client.send(event);
            } catch (Exception e) {
                client.complete();
                clients.remove(client);
            }
        }
    }
}

