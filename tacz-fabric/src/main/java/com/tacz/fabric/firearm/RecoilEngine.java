package com.tacz.fabric.firearm;

import java.util.Random;

/**
 * TACZ-inspired camera recoil impulse & spring-damped recovery engine.
 */
public class RecoilEngine {
    private float pendingPitch;
    private float pendingYaw;
    private final Random random = new Random();

    public record RecoilStep(float deltaPitch, float deltaYaw) {}

    public void addShotRecoil(float pitchDeg, float yawDeg, boolean aiming, boolean crouching) {
        float stanceMult = (aiming ? 0.65f : 1.0f) * (crouching ? 0.78f : 1.0f);
        float p = pitchDeg * stanceMult * (0.85f + random.nextFloat() * 0.3f);
        float y = yawDeg * stanceMult * ((random.nextFloat() * 2.0f) - 1.0f);
        pendingPitch += p;
        pendingYaw += y;
    }

    public RecoilStep consumeTick() {
        float dp = pendingPitch * 0.45f;
        float dy = pendingYaw * 0.45f;
        pendingPitch -= dp;
        pendingYaw -= dy;
        if (Math.abs(pendingPitch) < 0.005f) pendingPitch = 0f;
        if (Math.abs(pendingYaw) < 0.005f) pendingYaw = 0f;
        return new RecoilStep(dp, dy);
    }

    public float getPendingPitch() {
        return pendingPitch;
    }
}
