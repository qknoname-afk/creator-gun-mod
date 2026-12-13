package dev.aeronautics.fabric.propulsion;

import org.joml.Vector3d;

/**
 * Raycast spring-damper suspension and longitudinal/lateral tire traction model
 * for the Create Aeronautics Offroad wheeled vehicle subsystem.
 */
public final class WheelPhysics {
    public record SuspensionResult(Vector3d worldForce, double compression) {}

    private WheelPhysics() {}

    /**
     * Evaluates spring-damper suspension force and tire drive/braking/lateral grip forces.
     */
    public static SuspensionResult evaluateWheel(
            double restLength,
            double hitDistance,
            double prevCompression,
            double springStiffness,
            double damperCoeff,
            Vector3d worldUp,
            Vector3d wheelForward,
            Vector3d wheelRight,
            Vector3d contactPointVel,
            double driveThrottle,
            boolean braking,
            double dt
    ) {
        if (hitDistance >= restLength || dt <= 0.0) {
            return new SuspensionResult(new Vector3d(), 0.0);
        }

        double compression = (restLength - hitDistance) / restLength;
        double compressionVel = (compression - prevCompression) / dt;
        double normalForce = Math.max(0.0, springStiffness * compression + damperCoeff * compressionVel);

        Vector3d totalForce = new Vector3d(worldUp).mul(normalForce);

        // Longitudinal traction (engine drive or brake)
        double forwardVel = contactPointVel.dot(wheelForward);
        double driveForce = braking
                ? -Math.signum(forwardVel) * Math.min(Math.abs(forwardVel) * 180.0, normalForce * 1.1)
                : driveThrottle * normalForce * 0.85;
        totalForce.fma(driveForce, wheelForward);

        // Lateral anti-slip grip
        double lateralVel = contactPointVel.dot(wheelRight);
        double maxLateralGrip = normalForce * 1.25;
        double lateralForce = Math.max(-maxLateralGrip, Math.min(maxLateralGrip, -lateralVel * 140.0));
        totalForce.fma(lateralForce, wheelRight);

        return new SuspensionResult(totalForce, compression);
    }
}
