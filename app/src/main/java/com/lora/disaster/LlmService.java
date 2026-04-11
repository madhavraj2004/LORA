package com.lora.disaster;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

import java.util.function.Consumer;

public class LlmService extends Service {

    private final IBinder binder      = new LocalBinder();
    private long          modelCtxPtr = 0;
    private boolean       modelLoaded = false;

    public class LocalBinder extends Binder {
        public LlmService getService() { return LlmService.this; }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Notification notif = new NotificationCompat.Builder(this, "ble_service")
                .setContentTitle("AI assistant active")
                .setContentText("Phi-3 model running")
                .setSmallIcon(R.drawable.ic_add)
                .build();
        startForeground(1, notif);
    }

    public void initModel(Runnable onReady, Consumer<String> onError) {
        if (modelLoaded) { onReady.run(); return; }

        if (!MemoryManager.canLoadLlm(this)) {
            onError.accept("Not enough RAM — need at least 400 MB free");
            return;
        }

        new Thread(() -> {
            try {
                if (!ModelDownloadManager.isModelReady(this)) {
                    new Handler(Looper.getMainLooper()).post(() ->
                            onError.accept("Model not downloaded yet"));
                    return;
                }

                String modelPath = ModelDownloadManager.getModelFile(this)
                        .getAbsolutePath();

                new Handler(Looper.getMainLooper()).post(() ->
                        onError.accept("__status__Loading model into RAM..."));

                modelCtxPtr = LlamaBridge.loadModel(modelPath, 2048, 4);

                if (modelCtxPtr == 0) {
                    new Handler(Looper.getMainLooper()).post(() ->
                            onError.accept("Model load failed — file may be corrupted"));
                    return;
                }

                modelLoaded = true;
                new Handler(Looper.getMainLooper()).post(onReady);

            } catch (UnsatisfiedLinkError e) {
                new Handler(Looper.getMainLooper()).post(() ->
                        onError.accept("Native library error: " + e.getMessage()));
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() ->
                        onError.accept("Exception: " + e.getMessage()));
            }
        }).start();
    }

    public void infer(String userQuery,
                      Consumer<String> onToken,
                      Runnable onDone,
                      Consumer<String> onError) {
        if (!modelLoaded || modelCtxPtr == 0) {
            onError.accept("Model not loaded");
            return;
        }

        String prompt = "<|system|>\n"
                + "You are a disaster safety expert. "
                + "Give clear step-by-step emergency guidance. "
                + "Be concise and actionable.\n"
                + "<|end|>\n"
                + "<|user|>\n"
                + userQuery + "\n"
                + "<|end|>\n"
                + "<|assistant|>\n";

        new Thread(() -> {
            try {
                LlamaBridge.infer(
                        modelCtxPtr,
                        prompt,
                        512,
                        0.3f,
                        token -> new Handler(Looper.getMainLooper())
                                .post(() -> onToken.accept(token))
                );
                new Handler(Looper.getMainLooper()).post(onDone);
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() ->
                        onError.accept(e.getMessage()));
            }
        }).start();
    }

    public void unloadModel() {
        if (modelCtxPtr != 0) {
            LlamaBridge.freeModel(modelCtxPtr);
            modelCtxPtr = 0;
            modelLoaded = false;
            MemoryManager.requestGc();
        }
    }

    public boolean isModelLoaded() { return modelLoaded; }

    @Override public IBinder onBind(Intent intent) { return binder; }

    @Override
    public void onDestroy() {
        unloadModel();
        super.onDestroy();
    }
}