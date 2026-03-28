package com.lora.disaster;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import java.util.function.Consumer;

public class LlmService extends Service {

    private final IBinder binder = new LocalBinder();
    private boolean modelLoaded = false;

    public class LocalBinder extends Binder {
        public LlmService getService() { return LlmService.this; }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Notification notif = new NotificationCompat.Builder(this, "ble_service")
                .setContentTitle("AI assistant active")
                .setSmallIcon(R.drawable.ic_add)
                .build();
        startForeground(1, notif);
    }

    public void initModel(Runnable onReady, Consumer<String> onError) {
        // Stub — real MLC LLM integration goes here once AAR is added
        // For now simulate a successful load after 1 second
        new android.os.Handler(android.os.Looper.getMainLooper())
                .postDelayed(() -> {
                    modelLoaded = true;
                    onReady.run();
                }, 1000);
    }

    public void infer(String userQuery,
                      Consumer<String> onToken,
                      Runnable onDone,
                      Consumer<String> onError) {
        if (!modelLoaded) {
            onError.accept("Model not loaded");
            return;
        }
        // Stub response — replace with real inference
        new android.os.Handler(android.os.Looper.getMainLooper())
                .postDelayed(() -> {
                    onToken.accept("AI stub response for: " + userQuery);
                    onDone.run();
                }, 500);
    }

    public void unloadModel() {
        modelLoaded = false;
    }

    @Override
    public IBinder onBind(Intent intent) { return binder; }

    @Override
    public void onDestroy() {
        unloadModel();
        super.onDestroy();
    }
}