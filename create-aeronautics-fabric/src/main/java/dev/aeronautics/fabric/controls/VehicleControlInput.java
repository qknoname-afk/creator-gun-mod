package dev.aeronautics.fabric.controls;

/**
 * Player vehicle control input snapshot sent from client to server.
 */
public record VehicleControlInput(
        float throttle,
        float pitch,
        float yaw,
        float roll,
        float burner,
        boolean brakeOrVent
) {
    public static final VehicleControlInput ZERO = new VehicleControlInput(0f, 0f, 0f, 0f, 0f, false);

    public VehicleControlInput clamped() {
        return new VehicleControlInput(
                clamp(throttle, -1f, 1f),
                clamp(pitch, -1f, 1f),
                clamp(yaw, -1f, 1f),
                clamp(roll, -1f, 1f),
                clamp(burner, 0f, 1f),
                brakeOrVent
        );
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
