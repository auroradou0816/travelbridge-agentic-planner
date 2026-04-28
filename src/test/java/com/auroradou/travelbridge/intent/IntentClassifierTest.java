package com.auroradou.travelbridge.intent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.ai.mcp.client.enabled=false")
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".+")
class IntentClassifierTest {

    @Autowired
    private IntentClassifier classifier;

    @Test
    void chat() {
        assertThat(classifier.classify("你好啊", List.of())).isEqualTo(IntentType.CHAT);
    }

    @Test
    void policy() {
        assertThat(classifier.classify("经济舱改签费多少", List.of())).isEqualTo(IntentType.POLICY);
    }

    @Test
    void tool() {
        assertThat(classifier.classify("明天上海下雨吗", List.of())).isEqualTo(IntentType.TOOL);
    }

    @Test
    void booking() {
        assertThat(classifier.classify("帮我订明天去北京的机票", List.of())).isEqualTo(IntentType.BOOKING);
    }

    @Test
    void hybrid() {
        assertThat(classifier.classify("订一张去北京的机票顺便告诉我改签规则", List.of())).isEqualTo(IntentType.HYBRID);
    }
}
