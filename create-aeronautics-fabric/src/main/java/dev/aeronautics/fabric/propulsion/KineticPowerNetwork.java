package dev.aeronautics.fabric.propulsion;

/**
 * Standalone kinetic power and stress-unit (SU) transmission network for Create Aeronautics Fabric.
 * Replaces Create's rotational network when Create is not installed on Minecraft 26.4 Fabric.
 */
public class KineticPowerNetwork {
    private double generatedSu;
    private double consumedSu;
    private double targetRpm;
    private boolean overstressed;

    public void recalculate(int shaftCount, int propellerCount, double throttle, boolean engineActive) {
        double baseEngineSu = engineActive ? 1024.0 : 0.0;
        this.generatedSu = baseEngineSu + shaftCount * 64.0;
        double desiredRpm = engineActive ? Math.abs(throttle) * 256.0 : 0.0;
        this.consumedSu = propellerCount * desiredRpm * 2.0;
        this.overstressed = this.consumedSu > this.generatedSu && this.generatedSu > 0.0;
        if (this.overstressed) {
            this.targetRpm = 0.0;
        } else {
            this.targetRpm = Math.signum(throttle) * desiredRpm;
        }
    }

    public double getGeneratedSu() {
        return generatedSu;
    }

    public double getConsumedSu() {
        return consumedSu;
    }

    public double getTargetRpm() {
        return targetRpm;
    }

    public boolean isOverstressed() {
        return overstressed;
    }
}
