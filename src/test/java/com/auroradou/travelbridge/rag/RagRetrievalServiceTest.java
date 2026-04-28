package com.auroradou.travelbridge.rag;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
    "spring.ai.openai.api-key=test-key",
    "spring.ai.mcp.client.enabled=false"
})
class RagRetrievalServiceTest {

    @Autowired
    private RagRetrievalService rag;

    @Test
    void retrieveRefund() {
        var docs = rag.retrieve("How long does a refund take?", 4);
        assertThat(docs).isNotEmpty();
    }

    @Test
    void filterByCategory() {
        var docs = rag.retrieve("change fee", 4, Set.of("change"));
        assertThat(docs).isNotEmpty();
        assertThat(docs).allSatisfy(document ->
            assertThat(document.getMetadata().get("category")).isEqualTo("change"));
    }
}
