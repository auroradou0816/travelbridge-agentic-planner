package com.auroradou.travelbridge.agent;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
    "spring.ai.openai.api-key=test-key",
    "spring.ai.mcp.client.enabled=false"
})
@Transactional
class AgentTraceServiceTest {

    @Autowired
    private AgentTraceService traceService;

    @Autowired
    private AgentTraceRepository traceRepository;

    @Test
    void recordsMonotonicStepsForSession() {
        String sessionId = "trace-test-" + UUID.randomUUID();

        traceService.startSession(sessionId, "Plan Tokyo for three days");
        traceService.recordToolCall(sessionId, "TripRecommendationTool.recommend", "destination=Tokyo, days=3");
        traceService.recordToolResult(sessionId, "TripRecommendationTool.recommend", "Tokyo itinerary");
        traceService.recordFinal(sessionId, "Final plan");

        var traces = traceRepository.findBySessionIdOrderByStepNumberAsc(sessionId);

        assertThat(traces).hasSize(4);
        assertThat(traces).extracting(AgentTrace::getStepNumber).containsExactly(0, 1, 2, 3);
        assertThat(traces).extracting(AgentTrace::getStepType)
            .containsExactly("GOAL", "TOOL_CALL", "TOOL_RESULT", "FINAL");
        assertThat(traces.get(1).getToolName()).isEqualTo("TripRecommendationTool.recommend");
        assertThat(traces.get(2).getToolName()).isEqualTo("TripRecommendationTool.recommend");
    }
}
