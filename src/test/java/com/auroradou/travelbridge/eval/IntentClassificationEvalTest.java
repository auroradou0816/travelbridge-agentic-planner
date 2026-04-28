package com.auroradou.travelbridge.eval;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.auroradou.travelbridge.intent.IntentClassifier;
import com.auroradou.travelbridge.intent.IntentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.ai.mcp.client.enabled=false")
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".+")
class IntentClassificationEvalTest {

    @Autowired
    private IntentClassifier classifier;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void evaluateIntentClassification() throws IOException {
        List<IntentSample> samples = loadSamples();
        Map<IntentType, IntentStats> perIntent = new EnumMap<>(IntentType.class);
        List<Result> failures = new ArrayList<>();
        int correct = 0;

        for (IntentSample sample : samples) {
            IntentType expected = IntentType.valueOf(sample.expected());
            IntentType actual = classifier.classify(sample.input(), List.<Message>of());
            perIntent.computeIfAbsent(expected, key -> new IntentStats()).record(actual == expected);
            if (actual == expected) {
                correct++;
            } else {
                failures.add(new Result(sample.id(), sample.input(), expected.name(), actual.name()));
            }
        }

        EvalReportWriter.appendSection("Intent Classification Eval",
            renderReport(samples.size(), correct, perIntent, failures));

        assertThat((double) correct / samples.size()).isGreaterThanOrEqualTo(0.80);
    }

    private List<IntentSample> loadSamples() throws IOException {
        try (var inputStream = new ClassPathResource("eval/intent-gold.json").getInputStream()) {
            return objectMapper.readValue(inputStream, new TypeReference<>() {
            });
        }
    }

    private String renderReport(int total, int correct, Map<IntentType, IntentStats> perIntent, List<Result> failures) {
        double accuracy = (double) correct / total;
        StringBuilder markdown = new StringBuilder();
        markdown.append("|Total|Correct|Accuracy|\n");
        markdown.append("|---:|---:|---:|\n");
        markdown.append("|").append(total).append("|").append(correct).append("|")
            .append(percent(accuracy)).append("|\n\n");

        markdown.append("|Intent|Total|Correct|Accuracy|\n");
        markdown.append("|---|---:|---:|---:|\n");
        for (IntentType intent : IntentType.values()) {
            IntentStats stats = perIntent.getOrDefault(intent, new IntentStats());
            markdown.append("|").append(intent).append("|").append(stats.total).append("|")
                .append(stats.correct).append("|").append(percent(stats.accuracy())).append("|\n");
        }

        markdown.append("\n|Failed ID|Input|Expected|Actual|\n");
        markdown.append("|---:|---|---|---|\n");
        failures.stream().limit(5).forEach(result -> markdown.append("|")
            .append(result.id()).append("|").append(escape(result.input())).append("|")
            .append(result.expected()).append("|").append(result.actual()).append("|\n"));
        if (failures.isEmpty()) {
            markdown.append("|-|-|-|-|\n");
        }
        return markdown.toString();
    }

    private String percent(double value) {
        return "%.2f%%".formatted(value * 100);
    }

    private String escape(String value) {
        return value.replace("|", "\\|").replace("\n", " ");
    }

    record IntentSample(int id, String input, String expected) {
    }

    record Result(int id, String input, String expected, String actual) {
    }

    static class IntentStats {
        int total;
        int correct;

        void record(boolean hit) {
            total++;
            if (hit) {
                correct++;
            }
        }

        double accuracy() {
            return total == 0 ? 0 : (double) correct / total;
        }
    }
}
