package com.tews.hrmbrain.brain;

public final class HrmMath {
    private HrmMath() {}

    public static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    public static float sigmoid(float value) {
        return (float) (1.0 / (1.0 + Math.exp(-value)));
    }

    public static float lerp(float a, float b, float t) {
        float clamped = clamp(t, 0.0f, 1.0f);
        return a + (b - a) * clamped;
    }
}
