package com.auroradou.travelbridge.tools;

import com.auroradou.travelbridge.agent.AgentTraceContext;
import com.auroradou.travelbridge.agent.AgentTraceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class WeatherTool {

    private final AgentTraceService agentTraceService;
    private final RestClient restClient = RestClient.create();

    public record WeatherReport(String city, double temperatureC, double windKmh, String description) {
    }

    @Tool(description = "Get current weather for a given city. Use when user asks about weather, temperature, or travel conditions. Input: city name in English or Chinese.")
    @SuppressWarnings("unchecked")
    public WeatherReport getWeather(
        @ToolParam(description = "City name, e.g. 'Beijing' or '北京'") String city) {
        log.info("WeatherTool called for city={}", city);
        traceToolCall("WeatherTool.getWeather", "city=" + city);
        String normalizedCity = normalizeCity(city);
        Map<?, ?> geo = restClient.get()
            .uri("https://geocoding-api.open-meteo.com/v1/search?name={c}&count=1&language=en", normalizedCity)
            .retrieve()
            .body(Map.class);
        if (geo == null) {
            return traceToolResult("WeatherTool.getWeather",
                new WeatherReport(city, 0, 0, "Weather service unavailable"));
        }
        List<Map<String, Object>> results = (List<Map<String, Object>>) geo.get("results");
        if (results == null || results.isEmpty()) {
            return traceToolResult("WeatherTool.getWeather",
                new WeatherReport(city, 0, 0, "City not found"));
        }
        Map<String, Object> location = results.getFirst();
        double latitude = numberValue(location.get("latitude"));
        double longitude = numberValue(location.get("longitude"));
        Map<?, ?> forecast = restClient.get()
            .uri("https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,weather_code,wind_speed_10m&timezone=auto",
                latitude, longitude)
            .retrieve()
            .body(Map.class);
        if (forecast == null) {
            return traceToolResult("WeatherTool.getWeather",
                new WeatherReport(city, 0, 0, "Weather service unavailable"));
        }
        Map<String, Object> current = (Map<String, Object>) forecast.get("current");
        if (current == null) {
            return traceToolResult("WeatherTool.getWeather",
                new WeatherReport(city, 0, 0, "Current weather unavailable"));
        }
        double temperature = numberValue(current.get("temperature_2m"));
        double wind = numberValue(current.get("wind_speed_10m"));
        int code = (int) numberValue(current.get("weather_code"));
        return traceToolResult("WeatherTool.getWeather",
            new WeatherReport(city, temperature, wind, weatherCodeText(code)));
    }

    private void traceToolCall(String toolName, String input) {
        String sessionId = AgentTraceContext.get();
        if (sessionId != null) {
            agentTraceService.recordToolCall(sessionId, toolName, input);
        }
    }

    private WeatherReport traceToolResult(String toolName, WeatherReport output) {
        String sessionId = AgentTraceContext.get();
        if (sessionId != null) {
            agentTraceService.recordToolResult(sessionId, toolName, String.valueOf(output));
        }
        return output;
    }

    private String normalizeCity(String city) {
        return switch (city == null ? "" : city.trim()) {
            case "北京" -> "Beijing";
            case "上海" -> "Shanghai";
            case "广州" -> "Guangzhou";
            case "深圳" -> "Shenzhen";
            case "成都" -> "Chengdu";
            case "东京" -> "Tokyo";
            case "大阪" -> "Osaka";
            case "京都" -> "Kyoto";
            default -> city;
        };
    }

    private double numberValue(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0;
    }

    private String weatherCodeText(int code) {
        return switch (code) {
            case 0 -> "Clear sky";
            case 1, 2, 3 -> "Partly cloudy";
            case 45, 48 -> "Fog";
            case 51, 53, 55 -> "Drizzle";
            case 61, 63, 65 -> "Rain";
            case 71, 73, 75 -> "Snow";
            case 95 -> "Thunderstorm";
            default -> "Code " + code;
        };
    }
}
