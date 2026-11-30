package com.guizx.touchspace;

import android.content.Context;

public final class ProbeUserService extends ITouchProbe.Stub {
    private volatile float currentScaleX = 1.0f;
    private volatile float currentScaleY = 1.0f;
    static {
        System.loadLibrary("touchprobe");
    }

    public ProbeUserService() {
        super();
    }

    public ProbeUserService(Context context) {
        this();
    }

    private static native String nativeProbe(String eventPath, float scaleX, float scaleY);

    @Override
    public String runProbe(String eventPath, float scaleX, float scaleY) {
        if (!"/dev/input/event6".equals(eventPath)) {
            return "ERRO: caminho não autorizado";
        }
        return nativeProbe(eventPath, scaleX, scaleY);
    }

    @Override
    public void setSensitivity(float scaleX, float scaleY) {
        currentScaleX = Math.max(1.0f, Math.min(10.0f, scaleX));
        currentScaleY = Math.max(1.0f, Math.min(10.0f, scaleY));
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}
