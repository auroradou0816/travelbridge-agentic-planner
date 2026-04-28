package com.loiane.springfly.handler;

import com.loiane.springfly.intent.IntentType;
import reactor.core.publisher.Flux;

public interface IntentHandler {

    IntentType supports();

    Flux<String> handle(String input, String sessionId);
}
