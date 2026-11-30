package com.guizx.touchspace.engine;

public final class SensitivityEngine {
    public static final SensitivityEngine INSTANCE = new SensitivityEngine();
    private SensitivityEngine() {}
    private volatile float scaleX = 1.0f;
    private volatile float scaleY = 1.0f;

    public void setScaleX(float value) {
        scaleX = clamp(value);
    }

    public void setScaleY(float value) {
        scaleY = clamp(value);
    }

    public float getScaleX() {
        return scaleX;
    }

    public float getScaleY() {
        return scaleY;
    }

    public float transformX(float delta) {
        return delta * scaleX;
    }

    public float transformY(float delta) {
        return delta * scaleY;
    }

    private float clamp(float value) {
        return Math.max(1.0f, Math.min(10.0f, value));
    }
}
