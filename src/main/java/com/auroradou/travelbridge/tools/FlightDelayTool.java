package com.auroradou.travelbridge.tools;

import com.auroradou.travelbridge.agent.AgentTraceContext;
import com.auroradou.travelbridge.agent.AgentTraceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@RequiredArgsConstructor
@Slf4j
public class FlightDelayTool {

    private final AgentTraceService agentTraceService;

    public record DelayReport(String flightNumber, boolean delayed, int delayMinutes, String reason) {
    }

    @Tool(description = "Check delay status for a flight. Returns mock data based on flight number hash, suitable for demo. Input: flight number like 'CA981'.")
    public DelayReport getDelay(
        @ToolParam(description = "Flight number, e.g. 'CA981'") String flightNumber) {
        log.info("FlightDelayTool called for flight={}", flightNumber);
        traceToolCall("FlightDelayTool.getDelay", "flightNumber=" + flightNumber);
        int hash = Math.abs(Objects.hash(flightNumber));
        boolean delayed = hash % 3 != 0;
        int minutes = delayed ? (hash % 90) + 15 : 0;
        String reason = !delayed ? "On schedule" : switch (hash % 4) {
            case 0 -> "Weather at origin";
            case 1 -> "Air traffic control";
            case 2 -> "Late-arriving aircraft";
            default -> "Crew availability";
        };
        return traceToolResult("FlightDelayTool.getDelay", new DelayReport(flightNumber, delayed, minutes, reason));
    }

    private void traceToolCall(String toolName, String input) {
        String sessionId = AgentTraceContext.get();
        if (sessionId != null) {
            agentTraceService.recordToolCall(sessionId, toolName, input);
        }
    }

    private DelayReport traceToolResult(String toolName, DelayReport output) {
        String sessionId = AgentTraceContext.get();
        if (sessionId != null) {
            agentTraceService.recordToolResult(sessionId, toolName, String.valueOf(output));
        }
        return output;
    }
}
