package com.tacz.fabric.weapon;

public enum BoltType {
    OPEN_BOLT,
    CLOSED_BOLT,
    MANUAL_ACTION;

    public static BoltType fromString(String s) {
        if (s == null) return CLOSED_BOLT;
        return switch (s.toLowerCase()) {
            case "open_bolt" -> OPEN_BOLT;
            case "manual_action" -> MANUAL_ACTION;
            default -> CLOSED_BOLT;
        };
    }
}
