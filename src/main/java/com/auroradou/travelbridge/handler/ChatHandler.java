package com.auroradou.travelbridge.handler;

import com.auroradou.travelbridge.intent.IntentType;
import com.auroradou.travelbridge.session.SessionMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Component
@RequiredArgsConstructor
@Slf4j
public class ChatHandler implements IntentHandler {

    private static final String SYSTEM = "你是友好的旅游助手,用中文简洁回答用户的日常问题。";

    private final ChatModel chatModel;
    private final SessionMemoryService memory;

    @Override
    public IntentType supports() {
        return IntentType.CHAT;
    }

    @Override
    public Flux<String> handle(String input, String sessionId) {
        log.info("Handling CHAT intent for sessionId={}", sessionId);
        var history = memory.getRecent(sessionId, 5);
        var spec = ChatClient.create(chatModel).prompt().system(SYSTEM);
        if (!history.isEmpty()) {
            spec = spec.messages(history);
        }
        return spec.user(input).stream().content();
    }
}
