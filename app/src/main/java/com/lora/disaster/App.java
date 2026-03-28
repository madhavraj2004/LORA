package com.lora.disaster;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

public class App extends Application {

    private BleManager bleManager;
    private AppDatabase database;

    @Override
    public void onCreate() {
        super.onCreate();
        bleManager = BleManager.getInstance(this);
        database   = AppDatabase.getInstance(this);
        createNotificationChannel();
    }

    public BleManager getBleManager() { return bleManager; }
    public AppDatabase getDatabase()  { return database; }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "ble_service",
                    "BLE connection service",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Keeps LoRa BLE connections alive");
            getSystemService(NotificationManager.class)
                    .createNotificationChannel(channel);
        }
    }
}
