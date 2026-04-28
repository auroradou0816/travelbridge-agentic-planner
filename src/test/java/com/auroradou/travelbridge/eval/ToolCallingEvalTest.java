package com.auroradou.travelbridge.eval;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.auroradou.travelbridge.service.BookingTools;
import com.auroradou.travelbridge.tools.FlightDelayTool;
import com.auroradou.travelbridge.tools.TripRecommendationTool;
import com.auroradou.travelbridge.tools.WeatherTool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.ai.mcp.client.enabled=false")
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".+")
class ToolCallingEvalTest {

    private static final String TOOL_SYSTEM = """
        You are a travel assistant evaluating tool calling. If the user asks about weather, flight delay,
        trip planning, or booking details, call the matching tool before answering. Do not answer these
        requests from memory.
        """;

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private WeatherTool weatherTool;

    @Autowired
    private FlightDelayTool delayTool;

    @Autowired
    private TripRecommendationTool tripTool;

    @Autowired
    private BookingTools bookingTools;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void evaluateToolCalling() throws Exception {
        List<ToolSample> samples = loadSamples();
        Logger logger = (Logger) LoggerFactory.getLogger("com.auroradou");
        Level originalLevel = logger.getLevel();
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        logger.setLevel(Level.INFO);

        int hits = 0;
        StringBuilder rows = new StringBuilder();
        try {
            for (ToolSample sample : samples) {
                appender.list.clear();
                ChatClient.create(chatModel).prompt()
                    .system(TOOL_SYSTEM)
                    .tools(weatherTool, delayTool, tripTool, bookingTools)
                    .user(sample.input())
                    .call()
                    .content();
                boolean hit = containsLogMarker(appender.list, logMarker(sample.expectedTool()));
                if (hit) {
                    hits++;
                }
                rows.append("|").append(sample.id()).append("|").append(escape(sample.input())).append("|")
                    .append(sample.expectedTool()).append("|").append(hit ? "Y" : "N").append("|\n");
                Thread.sleep(1000);
            }
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(originalLevel);
            appender.stop();
        }

        double hitRate = (double) hits / samples.size();
        EvalReportWriter.appendSection("Tool Calling Eval", renderReport(samples.size(), hits, hitRate, rows));

        assertThat(hitRate).isGreaterThanOrEqualTo(0.80);
    }

    private List<ToolSample> loadSamples() throws IOException {
        try (var inputStream = new ClassPathResource("eval/tool-gold.json").getInputStream()) {
            return objectMapper.readValue(inputStream, new TypeReference<>() {
            });
        }
    }

    private boolean containsLogMarker(List<ILoggingEvent> logs, String marker) {
        return logs.stream().anyMatch(event -> event.getFormattedMessage().contains(marker));
    }

    private String logMarker(String expectedTool) {
        return switch (expectedTool) {
            case "getWeather" -> "WeatherTool called";
            case "checkDelay" -> "FlightDelayTool called";
            case "recommendTrip" -> "TripRecommendationTool called";
            case "getBookingDetails" -> "BookingTools.getBookingDetails called";
            default -> expectedTool;
        };
    }

    private String renderReport(int total, int hits, double hitRate, StringBuilder rows) {
        return """
            |Total|Hits|Tool Hit Rate|
            |---:|---:|---:|
            |%d|%d|%.2f%%|

            |ID|Input|Expected Tool|Hit|
            |---:|---|---|---|
            %s
            """.formatted(total, hits, hitRate * 100, rows);
    }

    private String escape(String value) {
        return value.replace("|", "\\|").replace("\n", " ");
    }

    record ToolSample(
        int id,
        String input,
        @JsonProperty("expected_tool") String expectedTool
    ) {
    }
}
