package com.auroradou.travelbridge.debug;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * Dev-only diagnostic endpoints. Activate via --spring.profiles.active=dev.
 */
@RestController
@Profile("dev")
@RequestMapping("/debug")
@RequiredArgsConstructor
@Slf4j
public class DeepSeekSmokeTestController {

    private final ChatModel chatModel;

    @GetMapping("/deepseek-ping")
    public Map<String, Object> ping(@RequestParam(defaultValue = "用一句话介绍你自己") String q) {
        long start = System.currentTimeMillis();
        String response = ChatClient.create(chatModel)
            .prompt()
            .user(q)
            .call()
            .content();
        long elapsed = System.currentTimeMillis() - start;
        log.info("DeepSeek ping responded in {}ms", elapsed);
        return Map.of("question", q, "answer", response, "elapsed_ms", elapsed);
    }

    @GetMapping(value = "/deepseek-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamPing(@RequestParam(defaultValue = "用中文数到 5,每个数字一行") String q) {
        return ChatClient.create(chatModel)
            .prompt()
            .user(q)
            .stream()
            .content();
    }
}
