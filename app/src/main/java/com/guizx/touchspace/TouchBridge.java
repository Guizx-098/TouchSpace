package com.guizx.touchspace;

import android.os.RemoteException;
import com.guizx.touchspace.engine.SensitivityEngine;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class TouchBridge {
    private static volatile ITouchProbe service;
    private static final ExecutorService executor =
        Executors.newSingleThreadExecutor();

    private TouchBridge() {}

    public static void attach(ITouchProbe binder) {
        service = binder;
        publish();
    }

    public static void detach(ITouchProbe binder) {
        if (service == binder) {
            service = null;
        }
    }

    public static void publish() {
        final ITouchProbe target = service;
        if (target == null) return;

        final float x = SensitivityEngine.INSTANCE.getScaleX();
        final float y = SensitivityEngine.INSTANCE.getScaleY();

        executor.execute(() -> {
            try {
                if (service == target) {
                    target.setSensitivity(x, y);
                }
            } catch (RemoteException e) {
                detach(target);
            }
        });
    }

    public static boolean isConnected() {
        return service != null;
    }
}
