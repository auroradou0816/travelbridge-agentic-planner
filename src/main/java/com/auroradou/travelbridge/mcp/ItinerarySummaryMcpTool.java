package com.auroradou.travelbridge.mcp;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Profile("mcp-server")
@RequiredArgsConstructor
@Slf4j
public class ItinerarySummaryMcpTool {

    private final ItineraryOutboxRepository outboxRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Tool(
        name = "send_itinerary_summary",
        description = "Queue and send a generated itinerary summary for the current user session. "
            + "Use this after you finish a full travel itinerary."
    )
    public String sendItinerarySummary(
        @ToolParam(description = "Destination city name") String destination,
        @ToolParam(description = "Number of travel days") Integer days,
        @ToolParam(description = "Full itinerary summary text") String itineraryText,
        @ToolParam(description = "Current conversation session ID") String sessionId
    ) {
        log.info(
            "MCP tool send_itinerary_summary invoked for sessionId={} destination={} days={}",
            sessionId,
            destination,
            days
        );
        return outboxRepository.findBySessionIdAndDestination(sessionId, destination)
            .map(existing -> {
                log.info("MCP tool send_itinerary_summary already_sent for sessionId={} destination={}", sessionId, destination);
                return "already_sent";
            })
            .orElseGet(() -> createOutboxRecord(sessionId, destination, days, itineraryText));
    }

    private String createOutboxRecord(String sessionId, String destination, Integer days, String itineraryText) {
        try {
            ItineraryOutbox outbox = outboxRepository.save(ItineraryOutbox.builder()
                .sessionId(sessionId)
                .destination(destination)
                .days(days)
                .itineraryText(itineraryText)
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build());
            eventPublisher.publishEvent(new ItinerarySummaryEvent(outbox.getId(), destination, days, itineraryText));
            log.info("MCP tool send_itinerary_summary queued outboxId={}", outbox.getId());
            return "queued";
        } catch (DataIntegrityViolationException ex) {
            log.info("MCP tool send_itinerary_summary already_sent after unique constraint for sessionId={} destination={}",
                sessionId, destination);
            return "already_sent";
        }
    }
}
