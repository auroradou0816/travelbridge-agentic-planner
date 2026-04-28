package com.auroradou.travelbridge.agent;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class AgentTraceService {

    private static final int MAX_CONTENT_LENGTH = 1000;

    private final AgentTraceRepository traceRepository;
    private final ConcurrentHashMap<String, AtomicInteger> stepCounters = new ConcurrentHashMap<>();

    public void startSession(String sessionId, String goal) {
        stepCounters.put(sessionId, new AtomicInteger(0));
        save(sessionId, 0, "GOAL", goal, null);
    }

    public void recordToolCall(String sessionId, String toolName, String input) {
        save(sessionId, nextStep(sessionId), "TOOL_CALL", input, toolName);
    }

    public void recordToolResult(String sessionId, String toolName, String output) {
        save(sessionId, nextStep(sessionId), "TOOL_RESULT", output, toolName);
    }

    public void recordFinal(String sessionId, String finalAnswer) {
        save(sessionId, nextStep(sessionId), "FINAL", finalAnswer, null);
    }

    private int nextStep(String sessionId) {
        return stepCounters.computeIfAbsent(sessionId, key -> new AtomicInteger(0)).incrementAndGet();
    }

    private void save(String sessionId, int stepNumber, String stepType, String content, String toolName) {
        traceRepository.save(AgentTrace.builder()
            .sessionId(sessionId)
            .stepNumber(stepNumber)
            .stepType(stepType)
            .content(truncate(content))
            .toolName(toolName)
            .createdAt(LocalDateTime.now())
            .build());
    }

    private String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= MAX_CONTENT_LENGTH ? value : value.substring(0, MAX_CONTENT_LENGTH);
    }
}
