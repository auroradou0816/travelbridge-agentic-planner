package com.auroradou.travelbridge.mcp;

public record ItinerarySummaryEvent(Long outboxId, String destination, int days, String itineraryText) {
}
