package com.tacz.fabric.animation;

/**
 * Deterministic first-person & third-person weapon animation state machine.
 */
public class WeaponAnimationStateMachine {
    public enum AnimState {
        IDLE,
        DRAW,
        SHOOT,
        RELOAD_TACTICAL,
        RELOAD_EMPTY,
        INSPECT,
        BOLT_CYCLE
    }

    private AnimState currentState = AnimState.IDLE;
    private float stateElapsedSec = 0.0f;
    private float stateDurationSec = 0.0f;

    public void trigger(AnimState nextState, float durationSec) {
        this.currentState = nextState;
        this.stateElapsedSec = 0.0f;
        this.stateDurationSec = Math.max(0.05f, durationSec);
    }

    public void tick(float dtSec) {
        if (currentState == AnimState.IDLE) return;
        stateElapsedSec += dtSec;
        if (stateElapsedSec >= stateDurationSec) {
            currentState = AnimState.IDLE;
            stateElapsedSec = 0.0f;
            stateDurationSec = 0.0f;
        }
    }

    public AnimState getCurrentState() {
        return currentState;
    }

    public float getNormalizedProgress() {
        if (stateDurationSec <= 0f) return 0f;
        return Math.min(1.0f, stateElapsedSec / stateDurationSec);
    }

    /**
     * Smoothstep easing for recoil kickback / reload tilt interpolation.
     */
    public float getEasedProgress() {
        float t = getNormalizedProgress();
        return t * t * (3.0f - 2.0f * t);
    }
}
