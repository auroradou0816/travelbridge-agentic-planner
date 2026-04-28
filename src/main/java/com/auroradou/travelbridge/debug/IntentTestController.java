package com.auroradou.travelbridge.debug;

import com.auroradou.travelbridge.intent.IntentClassifier;
import com.auroradou.travelbridge.intent.IntentRouter;
import com.auroradou.travelbridge.intent.IntentType;
import com.auroradou.travelbridge.rag.RagRetrievalService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Dev-only diagnostic endpoints. Activate via --spring.profiles.active=dev.
 */
@RestController
@Profile("dev")
@RequestMapping("/api/intent")
@RequiredArgsConstructor
public class IntentTestController {

    private final IntentClassifier classifier;
    private final IntentRouter router;
    private final RagRetrievalService ragRetrievalService;

    @GetMapping("/classify")
    public Map<String, Object> classify(@RequestParam String msg) {
        IntentType intent = classifier.classify(msg, List.of());
        return Map.of("input", msg, "intent", intent.name());
    }

    @GetMapping(value = "/route", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> route(@RequestParam String msg,
                              @RequestParam(defaultValue = "debug-session") String sessionId) {
        return router.route(msg, sessionId);
    }

    @GetMapping("/rag-probe")
    public Map<String, Object> ragProbe(@RequestParam String msg,
                                        @RequestParam(required = false) String category) {
        Set<String> categories = category == null ? null : Arrays.stream(category.split(","))
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .collect(Collectors.toSet());
        List<Document> docs = ragRetrievalService.retrieve(msg, 4, categories);
        return Map.of(
            "query", msg,
            "count", docs.size(),
            "results", docs.stream().map(document -> Map.of(
                "category", document.getMetadata().getOrDefault("category", "?"),
                "source", document.getMetadata().getOrDefault("source", "?"),
                "score", document.getMetadata().getOrDefault("distance", "?"),
                "preview", document.getText().length() > 120 ? document.getText().substring(0, 120) + "..." : document.getText()
            )).toList()
        );
    }
}
