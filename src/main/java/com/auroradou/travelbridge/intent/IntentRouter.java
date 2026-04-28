package com.auroradou.travelbridge.intent;

import com.auroradou.travelbridge.handler.IntentHandler;
import com.auroradou.travelbridge.session.SessionMemoryService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class IntentRouter {

    private final IntentClassifier classifier;
    private final SessionMemoryService memory;
    private final List<IntentHandler> handlerList;
    private final Map<IntentType, IntentHandler> handlers = new EnumMap<>(IntentType.class);

    @PostConstruct
    void initHandlers() {
        for (IntentHandler handler : handlerList) {
            handlers.put(handler.supports(), handler);
        }
        log.info("Registered handlers: {}", handlers.keySet());
    }

    public Flux<String> route(String userInput, String sessionId) {
        var history = memory.getRecent(sessionId, 3);
        IntentType intent = classifier.classify(userInput, history);
        IntentHandler handler = handlers.get(intent);
        if (handler == null) {
            log.warn("No handler for intent {}, fallback to CHAT", intent);
            handler = handlers.get(IntentType.CHAT);
        }
        StringBuilder acc = new StringBuilder();
        IntentType resolvedIntent = intent;
        return handler.handle(userInput, sessionId)
            .doOnNext(acc::append)
            .doOnComplete(() -> {
                memory.append(sessionId, userInput, acc.toString());
                MDC.remove("intent");
            })
            .doOnError(e -> {
                log.error("Handler {} failed: {}", resolvedIntent, e.getMessage());
                MDC.remove("intent");
            });
    }
}
