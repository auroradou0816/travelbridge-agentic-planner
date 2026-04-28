package com.auroradou.travelbridge.agent;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AgentTraceRepository extends JpaRepository<AgentTrace, Long> {

    List<AgentTrace> findBySessionIdOrderByStepNumberAsc(String sessionId);
}
