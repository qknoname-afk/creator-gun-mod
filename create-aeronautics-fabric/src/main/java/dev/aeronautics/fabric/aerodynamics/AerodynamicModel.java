package dev.aeronautics.fabric.aerodynamics;

import dev.aeronautics.fabric.physics.RigidBodyState;
import org.joml.Vector3d;

/**
 * Aerodynamic drag, wing lift, and weathervane stability model for moving contraptions.
 */
public final class AerodynamicModel {
    private AerodynamicModel() {}

    public static double airDensityAtAltitude(double y) {
        return 1.225 * Math.max(0.12, Math.exp(-Math.max(0.0, y - 64.0) / 320.0));
    }

    /**
     * Applies quadratic aerodynamic drag and wing/sail lift forces to the rigid body.
     */
    public static void applyAerodynamics(
            RigidBodyState body,
            double frontalArea,
            double wingArea,
            double altitudeY
    ) {
        double speedSq = body.linearVelocity.lengthSquared();
        if (speedSq < 1e-6) return;

        double rho = airDensityAtAltitude(altitudeY);
        double speed = Math.sqrt(speedSq);
        Vector3d velDir = new Vector3d(body.linearVelocity).div(speed);

        // Quadratic parasitic drag: F_d = -0.5 * rho * v^2 * C_d * A
        double dragCoeff = 0.65;
        double dragMag = 0.5 * rho * speedSq * dragCoeff * Math.max(1.0, frontalArea);
        body.applyWorldForce(new Vector3d(velDir).mul(-dragMag));

        // Wing lift based on angle of attack relative to local forward/up axes
        if (wingArea > 0.0) {
            Vector3d forward = body.getForwardWorld();
            Vector3d up = body.getUpWorld();
            double forwardSpeed = body.linearVelocity.dot(forward);
            if (forwardSpeed > 0.5) {
                double verticalSlip = -body.linearVelocity.dot(up);
                double aoa = Math.atan2(verticalSlip, forwardSpeed);
                // Linear lift slope up to stall (~18 deg), then falloff
                double clampedAoA = Math.max(-0.35, Math.min(0.35, aoa));
                double cl = 2.0 * Math.PI * clampedAoA + 0.15; // slight camber
                double liftMag = 0.5 * rho * (forwardSpeed * forwardSpeed) * cl * wingArea;
                body.applyWorldForce(new Vector3d(up).mul(liftMag));
            }
        }
    }
}
