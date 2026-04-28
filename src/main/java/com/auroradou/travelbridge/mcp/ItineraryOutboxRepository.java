package com.auroradou.travelbridge.mcp;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

@Profile("mcp-server")
public interface ItineraryOutboxRepository extends JpaRepository<ItineraryOutbox, Long> {

    Optional<ItineraryOutbox> findBySessionIdAndDestination(String sessionId, String destination);
}
