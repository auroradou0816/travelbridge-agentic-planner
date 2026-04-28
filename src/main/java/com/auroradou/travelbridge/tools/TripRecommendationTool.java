package com.auroradou.travelbridge.tools;

import com.auroradou.travelbridge.agent.AgentTraceContext;
import com.auroradou.travelbridge.agent.AgentTraceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class TripRecommendationTool {

    public record TripDay(int day, String city, List<String> activities) {
    }

    public record TripPlan(String destination, int days, List<TripDay> itinerary, String summary) {
    }

    private final ChatModel chatModel;
    private final AgentTraceService agentTraceService;

    @Tool(description = "Generate a day-by-day trip recommendation. Use when user asks to plan a trip or wants itinerary suggestions. Input: destination city and number of days.")
    public TripPlan recommend(
        @ToolParam(description = "Destination city, e.g. '京都' or 'Tokyo'") String destination,
        @ToolParam(description = "Number of days, 1 to 7") int days) {
        log.info("TripRecommendationTool called destination={} days={}", destination, days);
        traceToolCall("TripRecommendationTool.recommend", "destination=" + destination + ", days=" + days);
        int safeDays = Math.max(1, Math.min(7, days));
        BeanOutputConverter<TripPlan> converter = new BeanOutputConverter<>(TripPlan.class);
        String prompt = """
            Plan a %d-day trip to %s. Return valid JSON matching this format:
            %s
            Each day should have 2-4 realistic activities.
            """.formatted(safeDays, destination, converter.getFormat());
        String raw = ChatClient.create(chatModel).prompt().user(prompt).call().content();
        return traceToolResult("TripRecommendationTool.recommend", converter.convert(stripCodeFences(raw)));
    }

    private void traceToolCall(String toolName, String input) {
        String sessionId = AgentTraceContext.get();
        if (sessionId != null) {
            agentTraceService.recordToolCall(sessionId, toolName, input);
        }
    }

    private TripPlan traceToolResult(String toolName, TripPlan output) {
        String sessionId = AgentTraceContext.get();
        if (sessionId != null) {
            agentTraceService.recordToolResult(sessionId, toolName, String.valueOf(output));
        }
        return output;
    }

    private String stripCodeFences(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```[a-zA-Z0-9]*\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed.trim();
    }
}
