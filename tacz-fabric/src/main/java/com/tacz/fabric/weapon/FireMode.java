package com.tacz.fabric.weapon;

public enum FireMode {
    SEMI,
    AUTO,
    BURST;

    public static FireMode fromString(String s) {
        if (s == null) return SEMI;
        return switch (s.toUpperCase()) {
            case "AUTO" -> AUTO;
            case "BURST" -> BURST;
            default -> SEMI;
        };
    }
}
