package com.auroradou.travelbridge.mcp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.context.annotation.Profile;

import java.time.LocalDateTime;

@Entity
@Profile("mcp-server")
@Table(
    name = "itinerary_outbox",
    uniqueConstraints = @UniqueConstraint(columnNames = {"session_id", "destination"})
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItineraryOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false, length = 100)
    private String sessionId;

    @Column(nullable = false, length = 100)
    private String destination;

    @Column(nullable = false)
    private Integer days;

    @Column(name = "itinerary_text", nullable = false, columnDefinition = "TEXT")
    private String itineraryText;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;
}
