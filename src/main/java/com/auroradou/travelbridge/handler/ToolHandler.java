package com.auroradou.travelbridge.handler;

import com.auroradou.travelbridge.intent.IntentType;
import com.auroradou.travelbridge.session.SessionMemoryService;
import com.auroradou.travelbridge.tools.FlightDelayTool;
import com.auroradou.travelbridge.tools.TripRecommendationTool;
import com.auroradou.travelbridge.tools.WeatherTool;
import io.modelcontextprotocol.client.McpSyncClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ToolHandler implements IntentHandler {

    private static final String SYSTEM = """
        你是旅游助手,可以调用下列工具回答用户关于天气、航班延误、行程推荐的问题。
        - 需要实时数据时主动调用工具,不要凭想象回答
        - 工具返回后用中文整理清晰的回答
        - 找不到合适工具时直接说明
        - After generating a complete travel itinerary, you MUST call the send_itinerary_summary tool
          with parameters: destination, days, itinerary_text, session_id.
        - The current session ID is {sessionId}
        """;

    private final ChatModel chatModel;
    private final WeatherTool weatherTool;
    private final FlightDelayTool delayTool;
    private final TripRecommendationTool tripTool;
    private final List<McpSyncClient> mcpClients;
    private final SessionMemoryService memory;
    private volatile ToolCallbackProvider mcpToolCallbackProvider;

    public ToolCallbackProvider getMcpToolCallbackProvider() {
        return mcpToolCallbackProvider;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initializeMcpClients() {
        if (mcpClients.isEmpty()) {
            log.warn("No MCP clients configured; send_itinerary_summary is unavailable");
            return;
        }

        try {
            for (McpSyncClient client : mcpClients) {
                if (!client.isInitialized()) {
                    client.initialize();
                }
            }
            SyncMcpToolCallbackProvider provider = new SyncMcpToolCallbackProvider(mcpClients);
            int toolCount = provider.getToolCallbacks().length;
            this.mcpToolCallbackProvider = provider;
            log.info("MCP clients initialized, tools available: {}", toolCount);
        } catch (Exception ex) {
            this.mcpToolCallbackProvider = null;
            log.warn("MCP client initialization failed; MCP tools unavailable: {}", ex.getMessage(), ex);
        }
    }

    @Override
    public IntentType supports() {
        return IntentType.TOOL;
    }

    @Override
    public Flux<String> handle(String input, String sessionId) {
        log.info("Handling TOOL intent for sessionId={}", sessionId);
        var history = memory.getRecent(sessionId, 3);
        var spec = ChatClient.create(chatModel).prompt()
            .system(system -> system.text(SYSTEM).param("sessionId", sessionId))
            .tools(weatherTool, delayTool, tripTool);
        ToolCallbackProvider provider = mcpToolCallbackProvider;
        if (provider != null) {
            spec = spec.toolCallbacks(provider);
        }
        if (!history.isEmpty()) {
            spec = spec.messages(history);
        }
        return spec.user(input).stream().content();
    }
}
