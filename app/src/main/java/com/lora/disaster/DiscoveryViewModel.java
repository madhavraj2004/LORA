package com.lora.disaster;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.lora.disaster.DeviceDao;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;

public class DiscoveryViewModel extends AndroidViewModel {

    private final BleManager bleManager;
    private final DeviceDao deviceDao;

    // Tracks which MACs are currently connected
    private final MutableLiveData<Set<String>> connectedMacs =
            new MutableLiveData<>(new HashSet<>());

    public DiscoveryViewModel(Application app, BleManager ble, AppDatabase db) {
        super(app);
        this.bleManager = ble;
        this.deviceDao  = db.deviceDao();
    }

    // ── Scanning ─────────────────────────────────────────────────────────────

    public void startScan() {
        bleManager.startDiscovery();
    }

    public void stopScan() {
        bleManager.stopDiscovery();
    }

    public LiveData<List<DeviceEntity>> getDiscoveredDevices() {
        return bleManager.getDiscoveredDevices();
    }

    // ── Connecting ───────────────────────────────────────────────────────────

    public void connectTo(String mac, String name,
                          BleConnectionCallback onConnected,
                          BleConnectionCallback onDisconnected) {

        bleManager.connectTo(mac, new BleManager.ConnectionCallback() {
            @Override
            public void onConnected(String m) {
                // Persist to DB
                Executors.newSingleThreadExecutor().execute(() -> {
                    DeviceEntity entity = new DeviceEntity();
                    entity.mac         = m;
                    entity.name        = name;
                    entity.isConnected = true;
                    entity.lastSeen    = System.currentTimeMillis();
                    deviceDao.upsert(entity);
                });

                // Update connected set LiveData
                Set<String> current = new HashSet<>(
                        connectedMacs.getValue() != null
                                ? connectedMacs.getValue()
                                : new HashSet<>());
                current.add(m);
                connectedMacs.postValue(current);

                onConnected.invoke(m);
            }

            @Override
            public void onDisconnected(String m) {
                Executors.newSingleThreadExecutor().execute(() ->
                        deviceDao.setConnected(m, false));

                Set<String> current = new HashSet<>(
                        connectedMacs.getValue() != null
                                ? connectedMacs.getValue()
                                : new HashSet<>());
                current.remove(m);
                connectedMacs.postValue(current);

                onDisconnected.invoke(m);
            }
        });
    }

    public void connectAll(BleConnectionCallback onConnected,
                           BleConnectionCallback onDisconnected) {
        List<DeviceEntity> devices = bleManager.getDiscoveredDevices().getValue();
        if (devices == null) return;
        for (DeviceEntity d : devices) {
            if (!isConnected(d.mac)) {
                connectTo(d.mac, d.name, onConnected, onDisconnected);
            }
        }
    }

    public boolean isConnected(String mac) {
        Set<String> set = connectedMacs.getValue();
        return set != null && set.contains(mac);
    }

    public LiveData<Set<String>> getConnectedMacs() { return connectedMacs; }

    public interface BleConnectionCallback {
        void invoke(String mac);
    }

    @Override
    protected void onCleared() {
        bleManager.stopDiscovery();
        super.onCleared();
    }
}