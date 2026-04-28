package com.auroradou.travelbridge.intent;

public enum IntentType {
    CHAT, POLICY, TOOL, BOOKING, HYBRID;

    public static IntentType fromString(String s) {
        if (s == null) {
            return CHAT;
        }
        String normalized = s.trim().toUpperCase();
        for (IntentType type : values()) {
            if (normalized.contains(type.name())) {
                return type;
            }
        }
        return CHAT;
    }
}
