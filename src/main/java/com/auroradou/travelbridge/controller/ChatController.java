package com.auroradou.travelbridge.controller;

import com.auroradou.travelbridge.intent.IntentRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.UUID;
import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final IntentRouter intentRouter;

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@RequestBody ChatRequest request) {
        String sessionId = resolveSessionId(request.sessionId());
        validateMessage(request.message());
        log.info("Streaming chat request for sessionId={}", sessionId);

        Flux<ServerSentEvent<String>> sessionEvent = Flux.just(event("session", sessionId));
        Flux<ServerSentEvent<String>> messageEvents = intentRouter.route(request.message(), sessionId)
            .map(token -> event("message", token))
            .concatWithValues(event("done", "[DONE]"))
            .onErrorResume(ex -> Flux.just(event("error", errorMessage(ex))));

        return Flux.concat(sessionEvent, messageEvents);
    }

    @PostMapping("/sync")
    public ChatResponse sync(@RequestBody ChatRequest request) throws ExecutionException, InterruptedException {
        String sessionId = resolveSessionId(request.sessionId());
        validateMessage(request.message());
        log.info("Sync chat request for sessionId={}", sessionId);

        String reply = String.join("", intentRouter.route(request.message(), sessionId).collectList().toFuture().get());
        return new ChatResponse(sessionId, reply);
    }

    private String resolveSessionId(String sessionId) {
        return StringUtils.hasText(sessionId) ? sessionId.trim() : UUID.randomUUID().toString();
    }

    private void validateMessage(String message) {
        if (!StringUtils.hasText(message)) {
            throw new IllegalArgumentException("message must not be blank");
        }
    }

    private String errorMessage(Throwable throwable) {
        return StringUtils.hasText(throwable.getMessage()) ? throwable.getMessage() : "Request failed";
    }

    private ServerSentEvent<String> event(String event, String data) {
        return ServerSentEvent.<String>builder()
            .event(event)
            .data(data)
            .build();
    }

    public record ChatRequest(String sessionId, String message) {
    }

    public record ChatResponse(String sessionId, String reply) {
    }
}
