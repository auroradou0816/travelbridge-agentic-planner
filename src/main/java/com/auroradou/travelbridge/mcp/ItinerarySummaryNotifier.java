package com.auroradou.travelbridge.mcp;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Profile("mcp-server")
@RequiredArgsConstructor
@Slf4j
public class ItinerarySummaryNotifier {

    private final ObjectProvider<ItineraryOutboxRepository> outboxRepositoryProvider;

    @Async
    @EventListener(ItinerarySummaryEvent.class)
    public void on(ItinerarySummaryEvent event) {
        ItineraryOutboxRepository outboxRepository = outboxRepositoryProvider.getIfAvailable();
        if (outboxRepository == null) {
            log.warn("Itinerary outbox repository is unavailable; skipping itinerary notification for outboxId={}", event.outboxId());
            return;
        }
        try {
            log.info(
                "[ITINERARY MAIL] To: traveler@example.com | Subject: Your {}-day trip to {} | Body: {}",
                event.days(),
                event.destination(),
                event.itineraryText()
            );
            outboxRepository.findById(event.outboxId()).ifPresentOrElse(outbox -> {
                outbox.setStatus("SENT");
                outbox.setSentAt(LocalDateTime.now());
                outboxRepository.save(outbox);
            }, () -> log.warn("Itinerary outbox record {} not found while marking SENT", event.outboxId()));
        } catch (Exception ex) {
            log.error("Failed to dispatch itinerary summary for outboxId={}: {}", event.outboxId(), ex.getMessage(), ex);
            outboxRepository.findById(event.outboxId()).ifPresent(outbox -> {
                outbox.setStatus("FAILED");
                outboxRepository.save(outbox);
            });
        }
    }
}
