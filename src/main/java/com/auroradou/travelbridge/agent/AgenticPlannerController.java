package com.auroradou.travelbridge.agent;

import com.auroradou.travelbridge.handler.ToolHandler;
import com.auroradou.travelbridge.service.BookingTools;
import com.auroradou.travelbridge.service.ValidationTools;
import com.auroradou.travelbridge.tools.FlightDelayTool;
import com.auroradou.travelbridge.tools.TripRecommendationTool;
import com.auroradou.travelbridge.tools.WeatherTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
@Slf4j
public class AgenticPlannerController {

    private static final String REACT_SYSTEM = """
        你是自主旅行规划 agent。用户给你一个高层目标，你必须：
        1. 拆解步骤，主动调用合适工具收集信息（天气、航班延误、行程推荐、订单查询）
        2. 综合所有信息生成完整方案
        3. 最后必须调用 send_itinerary_summary 工具发送汇总（参数 destination/days/itinerary_text/session_id）
        工具调用之间要主动衔接，不要等用户追问。当前 sessionId 是 {sessionId}。
        """;

    private final ChatModel chatModel;
    private final WeatherTool weatherTool;
    private final FlightDelayTool delayTool;
    private final TripRecommendationTool tripTool;
    private final BookingTools bookingTools;
    private final ValidationTools validationTools;
    private final AgentTraceService agentTraceService;
    private final AgentTraceRepository traceRepository;
    private final ToolHandler toolHandler;

    @PostMapping("/plan-and-book")
    public PlanResponse planAndBook(@RequestBody PlanRequest req) {
        String sessionId = resolveSessionId(req.sessionId());
        validateGoal(req.goal());
        log.info("Planning agent request for sessionId={}", sessionId);

        agentTraceService.startSession(sessionId, req.goal());
        AgentTraceContext.set(sessionId);
        try {
            var spec = ChatClient.create(chatModel).prompt()
                .system(system -> system.text(REACT_SYSTEM).param("sessionId", sessionId))
                .tools(weatherTool, delayTool, tripTool, bookingTools, validationTools);
            ToolCallbackProvider mcp = toolHandler.getMcpToolCallbackProvider();
            if (mcp != null) {
                spec = spec.toolCallbacks(mcp);
            }
            String result = spec.user(req.goal()).call().content();
            agentTraceService.recordFinal(sessionId, result);
            return new PlanResponse(sessionId, req.goal(), result,
                traceRepository.findBySessionIdOrderByStepNumberAsc(sessionId));
        } finally {
            AgentTraceContext.clear();
        }
    }

    @GetMapping("/trace/{sessionId}")
    public List<AgentTrace> trace(@PathVariable String sessionId) {
        return traceRepository.findBySessionIdOrderByStepNumberAsc(sessionId);
    }

    private String resolveSessionId(String sessionId) {
        return StringUtils.hasText(sessionId) ? sessionId.trim() : UUID.randomUUID().toString();
    }

    private void validateGoal(String goal) {
        if (!StringUtils.hasText(goal)) {
            throw new IllegalArgumentException("goal must not be blank");
        }
    }

    public record PlanRequest(String sessionId, String goal) {
    }

    public record PlanResponse(String sessionId, String goal, String finalAnswer, List<AgentTrace> trace) {
    }
}
