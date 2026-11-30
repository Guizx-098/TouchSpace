package com.guizx.touchspace;

import android.content.Context;

public final class ProbeUserService extends ITouchProbe.Stub {
    static {
        System.loadLibrary("touchprobe");
    }

    public ProbeUserService() {
        super();
    }

    public ProbeUserService(Context context) {
        this();
    }

    private static native String nativeProbe(String eventPath);

    @Override
    public String runProbe(String eventPath) {
        if (!"/dev/input/event6".equals(eventPath)) {
            return "ERRO: caminho não autorizado";
        }
        return nativeProbe(eventPath);
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}
