package com.auroradou.travelbridge.handler;

import com.auroradou.travelbridge.intent.IntentType;
import reactor.core.publisher.Flux;

public interface IntentHandler {

    IntentType supports();

    Flux<String> handle(String input, String sessionId);
}
