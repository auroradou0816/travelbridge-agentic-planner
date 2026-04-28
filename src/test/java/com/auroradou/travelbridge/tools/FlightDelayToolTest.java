package com.auroradou.travelbridge.tools;

import com.auroradou.travelbridge.agent.AgentTraceService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class FlightDelayToolTest {

    private final FlightDelayTool tool = new FlightDelayTool(mock(AgentTraceService.class));

    @Test
    void deterministic() {
        var first = tool.getDelay("CA981");
        var second = tool.getDelay("CA981");
        assertThat(first).isEqualTo(second);
    }

    @Test
    void fieldsPopulated() {
        var report = tool.getDelay("MU5100");
        assertThat(report.flightNumber()).isEqualTo("MU5100");
        assertThat(report.reason()).isNotBlank();
    }
}
