package com.auroradou.travelbridge.agent;

public final class AgentTraceContext {

    private static final InheritableThreadLocal<String> SESSION_ID = new InheritableThreadLocal<>();

    private AgentTraceContext() {
    }

    public static void set(String sessionId) {
        SESSION_ID.set(sessionId);
    }

    public static String get() {
        return SESSION_ID.get();
    }

    public static void clear() {
        SESSION_ID.remove();
    }
}
