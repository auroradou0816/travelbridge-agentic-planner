package com.auroradou.travelbridge.mcp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItinerarySummaryMcpToolTest {

    @Mock
    private ItineraryOutboxRepository outboxRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ItinerarySummaryMcpTool tool;

    @Captor
    private ArgumentCaptor<ItineraryOutbox> outboxCaptor;

    @Test
    void queuesAndPublishesWhenOutboxDoesNotExist() {
        when(outboxRepository.findBySessionIdAndDestination("session-1", "Kyoto")).thenReturn(Optional.empty());
        when(outboxRepository.save(any(ItineraryOutbox.class))).thenAnswer(invocation -> {
            ItineraryOutbox outbox = invocation.getArgument(0);
            outbox.setId(42L);
            return outbox;
        });

        String result = tool.sendItinerarySummary("Kyoto", 3, "Day 1...", "session-1");

        assertThat(result).isEqualTo("queued");
        verify(outboxRepository).save(outboxCaptor.capture());
        ItineraryOutbox saved = outboxCaptor.getValue();
        assertThat(saved.getSessionId()).isEqualTo("session-1");
        assertThat(saved.getDestination()).isEqualTo("Kyoto");
        assertThat(saved.getDays()).isEqualTo(3);
        assertThat(saved.getItineraryText()).isEqualTo("Day 1...");
        assertThat(saved.getStatus()).isEqualTo("PENDING");
        verify(eventPublisher).publishEvent(any(ItinerarySummaryEvent.class));
    }

    @Test
    void returnsAlreadySentWhenExistingOutboxIsFound() {
        when(outboxRepository.findBySessionIdAndDestination("session-1", "Kyoto"))
            .thenReturn(Optional.of(ItineraryOutbox.builder().id(1L).sessionId("session-1").destination("Kyoto").build()));

        String result = tool.sendItinerarySummary("Kyoto", 3, "Day 1...", "session-1");

        assertThat(result).isEqualTo("already_sent");
        verify(outboxRepository, never()).save(any(ItineraryOutbox.class));
        verify(eventPublisher, never()).publishEvent(any());
    }
}
