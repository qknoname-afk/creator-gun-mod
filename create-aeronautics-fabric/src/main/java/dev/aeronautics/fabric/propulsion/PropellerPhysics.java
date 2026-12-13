package dev.aeronautics.fabric.propulsion;

import dev.aeronautics.fabric.aerodynamics.AerodynamicModel;
import org.joml.Vector3d;

/**
 * Blade-element / disk-actuator propulsion model for Create Aeronautics propellers
 * (Wooden, Andesite, Smart, and Gyroscopic Propeller Bearings).
 */
public final class PropellerPhysics {
    public enum PropellerType {
        WOODEN(0.85, 2.0, 256.0),
        ANDESITE(1.15, 3.0, 256.0),
        SMART(1.45, 4.0, 512.0),
        GYROSCOPIC(1.60, 4.5, 512.0);

        public final double efficiency;
        public final double bladeRadius;
        public final double maxRpm;

        PropellerType(double efficiency, double bladeRadius, double maxRpm) {
            this.efficiency = efficiency;
            this.bladeRadius = bladeRadius;
            this.maxRpm = maxRpm;
        }
    }

    private PropellerPhysics() {}

    /**
     * Computes thrust magnitude in Newtons along the propeller's thrust axis.
     */
    public static double computeThrust(
            PropellerType type,
            double rpm,
            double bladePitchDeg,
            double forwardAirspeed,
            double altitudeY
    ) {
        double clampedRpm = Math.max(-type.maxRpm, Math.min(type.maxRpm, rpm));
        double omega = Math.abs(clampedRpm) * (2.0 * Math.PI / 60.0);
        if (omega < 0.05) return 0.0;

        double rho = AerodynamicModel.airDensityAtAltitude(altitudeY);
        double diskArea = Math.PI * type.bladeRadius * type.bladeRadius;
        double pitchFactor = Math.sin(Math.toRadians(Math.max(5.0, Math.min(60.0, bladePitchDeg))));

        // Static thrust proportional to rho * A * (omega * R)^2 * pitch, attenuated by advance ratio
        double tipSpeed = omega * type.bladeRadius;
        double advanceDropoff = Math.max(0.15, 1.0 - Math.max(0.0, forwardAirspeed) / Math.max(10.0, tipSpeed * 1.4));
        double direction = Math.signum(clampedRpm);

        return direction * 0.42 * rho * diskArea * tipSpeed * pitchFactor * type.efficiency * advanceDropoff * 24.0;
    }

    /**
     * Computes world-space thrust vector given local thrust axis and vehicle orientation.
     */
    public static Vector3d computeLocalThrustVector(
            PropellerType type,
            Vector3d localAxis,
            double rpm,
            double bladePitchDeg,
            double forwardAirspeed,
            double altitudeY
    ) {
        double mag = computeThrust(type, rpm, bladePitchDeg, forwardAirspeed, altitudeY);
        return new Vector3d(localAxis).normalize().mul(mag);
    }
}
