package com.loiane.springfly.mcp;

public record ItinerarySummaryEvent(Long outboxId, String destination, int days, String itineraryText) {
}
