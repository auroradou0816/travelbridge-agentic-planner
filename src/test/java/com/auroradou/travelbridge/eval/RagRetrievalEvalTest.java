package com.auroradou.travelbridge.eval;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.auroradou.travelbridge.rag.RagRetrievalService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
    "spring.ai.openai.api-key=test-key",
    "spring.ai.mcp.client.enabled=false"
})
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".+")
class RagRetrievalEvalTest {

    @Autowired
    private RagRetrievalService ragRetrievalService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void evaluateRagRetrieval() throws IOException {
        List<RagSample> samples = loadSamples();
        int hits = 0;
        StringBuilder rows = new StringBuilder();

        for (RagSample sample : samples) {
            List<Document> docs = ragRetrievalService.retrieve(sample.query(), 3);
            String combined = docs.stream()
                .map(document -> document.getText() + " " + document.getMetadata())
                .reduce("", (left, right) -> left + "\n" + right)
                .toLowerCase(Locale.ROOT);
            boolean keywordsHit = sample.expectedKeywords().stream()
                .allMatch(keyword -> combined.contains(keyword.toLowerCase(Locale.ROOT)));
            boolean docHit = docs.stream()
                .anyMatch(document -> String.valueOf(document.getMetadata().getOrDefault("source", ""))
                    .contains(sample.expectedDoc()));
            if (keywordsHit) {
                hits++;
            }
            rows.append("|").append(sample.id()).append("|").append(escape(sample.query())).append("|")
                .append(keywordsHit ? "Y" : "N").append("|")
                .append(docHit ? "Y" : "N").append("|")
                .append(escape(sample.expectedDoc())).append("|\n");
        }

        double recallAt3 = (double) hits / samples.size();
        EvalReportWriter.appendSection("RAG Retrieval Eval", renderReport(samples.size(), hits, recallAt3, rows));

        assertThat(recallAt3).isGreaterThanOrEqualTo(0.70);
    }

    private List<RagSample> loadSamples() throws IOException {
        try (var inputStream = new ClassPathResource("eval/rag-gold.json").getInputStream()) {
            return objectMapper.readValue(inputStream, new TypeReference<>() {
            });
        }
    }

    private String renderReport(int total, int hits, double recallAt3, StringBuilder rows) {
        return """
            |Total|Hits|Recall@3|
            |---:|---:|---:|
            |%d|%d|%.2f%%|

            |ID|Query|Keywords Hit|Expected Doc Hit|Expected Doc|
            |---:|---|---|---|---|
            %s
            """.formatted(total, hits, recallAt3 * 100, rows);
    }

    private String escape(String value) {
        return value.replace("|", "\\|").replace("\n", " ");
    }

    record RagSample(
        int id,
        String query,
        @JsonProperty("expected_keywords") List<String> expectedKeywords,
        @JsonProperty("expected_doc") String expectedDoc
    ) {
    }
}
