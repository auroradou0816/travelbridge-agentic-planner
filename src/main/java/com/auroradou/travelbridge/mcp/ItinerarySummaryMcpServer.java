package com.auroradou.travelbridge.mcp;

import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;
import java.util.Map;

@Configuration
@Profile("mcp-server")
@RequiredArgsConstructor
@Slf4j
public class ItinerarySummaryMcpServer {

    private static final String TOOL_NAME = "send_itinerary_summary";

    private static final String INPUT_SCHEMA = """
        {
          "type": "object",
          "properties": {
            "destination": {
              "type": "string",
              "description": "Destination city name"
            },
            "days": {
              "type": "integer",
              "description": "Number of travel days"
            },
            "itinerary_text": {
              "type": "string",
              "description": "Full itinerary summary text"
            },
            "session_id": {
              "type": "string",
              "description": "Current conversation session ID"
            }
          },
          "required": ["destination", "days", "itinerary_text", "session_id"]
        }
        """;

    private final ItinerarySummaryMcpTool tool;

    @Bean
    List<McpServerFeatures.SyncToolSpecification> itinerarySummarySyncToolSpecifications() {

        McpSchema.Tool spec = new McpSchema.Tool(
            TOOL_NAME,
            "Queue and send a generated itinerary summary for the current user session. "
                + "Use this after you finish a full travel itinerary.",
            INPUT_SCHEMA
        );

        log.info("Registering MCP sync tool specification '{}'", TOOL_NAME);
        return List.of(new McpServerFeatures.SyncToolSpecification(spec, (exchange, arguments) -> {
            String destination = stringArg(arguments, "destination");
            Integer days = intArg(arguments, "days");
            String itineraryText = stringArg(arguments, "itinerary_text");
            String sessionId = stringArg(arguments, "session_id");
            String result = tool.sendItinerarySummary(destination, days, itineraryText, sessionId);
            return new McpSchema.CallToolResult(result, false);
        }));
    }

    private String stringArg(Map<String, Object> arguments, String key) {
        Object value = arguments.get(key);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException("Missing required MCP argument: " + key);
        }
        return value.toString();
    }

    private Integer intArg(Map<String, Object> arguments, String key) {
        Object value = arguments.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required MCP argument: " + key);
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid integer MCP argument: " + key);
        }
    }
}
