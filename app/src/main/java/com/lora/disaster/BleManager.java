package com.lora.disaster;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.polidea.rxandroidble3.RxBleClient;
import com.polidea.rxandroidble3.RxBleConnection;
import com.polidea.rxandroidble3.RxBleDevice;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class BleManager {

    private final RxBleClient rxBleClient;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private static BleManager INSTANCE;

    private final Map<String, RxBleConnection> activeConnections = new ConcurrentHashMap<>();
    private final Map<String, Disposable> connectionDisposables = new ConcurrentHashMap<>();

    private final Map<String, List<byte[]>> chunkBuffers = new ConcurrentHashMap<>();

    private final MutableLiveData<List<DeviceEntity>> discoveredDevices =
            new MutableLiveData<>(new ArrayList<>());

    private final MutableLiveData<IncomingMessage> incomingMessages =
            new MutableLiveData<>();

    private BleManager(Context context) {
        this.rxBleClient = RxBleClient.create(context);
    }

    public static BleManager getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (BleManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new BleManager(context.getApplicationContext());
                }
            }
        }
        return INSTANCE;
    }

    // ───────────── DISCOVERY ─────────────

    public void startDiscovery() {
        List<DeviceEntity> found = new ArrayList<>();

        Disposable scan = rxBleClient.scanBleDevices()
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(result -> {

                    RxBleDevice dev = result.getBleDevice();

                    DeviceEntity entity = new DeviceEntity();
                    entity.mac = dev.getMacAddress();
                    entity.name = dev.getName();
                    entity.rssi = result.getRssi();
                    entity.lastSeen = System.currentTimeMillis();

                    boolean exists = false;
                    for (DeviceEntity e : found) {
                        if (e.mac.equals(entity.mac)) {
                            exists = true;
                            break;
                        }
                    }

                    if (!exists) {
                        found.add(entity);
                        discoveredDevices.postValue(new ArrayList<>(found));
                    }

                }, throwable ->
                        Log.e("BLE", "Scan error: " + throwable.getMessage()));

        disposables.add(scan);
    }

    public void stopDiscovery() {
        disposables.clear();
    }

    // ───────────── CONNECTION ─────────────

    public void connectTo(String mac, ConnectionCallback cb) {

        if (activeConnections.containsKey(mac)) {
            cb.onConnected(mac);
            return;
        }

        RxBleDevice device = rxBleClient.getBleDevice(mac);

        Disposable conn = device.establishConnection(false)
                .flatMap(connection ->
                        connection.discoverServices()
                                .flatMapObservable(services -> {

                                    // ✅ Check ESP32 UART Service
                                    if (services.getService(
                                            UUID.fromString(BleConstants.SERVICE_UUID)) == null) {
                                        return Observable.error(
                                                new RuntimeException("Not ESP32 device"));
                                    }

                                    activeConnections.put(mac, connection);
                                    cb.onConnected(mac);

                                    // ✅ Correct Observable chain
                                    return connection.setupNotification(
                                                    UUID.fromString(BleConstants.CHAR_TX_UUID))
                                            .flatMap(notificationObservable -> notificationObservable);
                                })
                )
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        bytes -> handleIncoming(mac, bytes),
                        throwable -> {
                            activeConnections.remove(mac);
                            cb.onDisconnected(mac);
                            Log.e("BLE", "Connection error: " + throwable.getMessage());
                        });

        connectionDisposables.put(mac, conn);
        disposables.add(conn);
    }

    public void disconnectFrom(String mac) {
        Disposable d = connectionDisposables.remove(mac);
        if (d != null && !d.isDisposed()) d.dispose();
        activeConnections.remove(mac);
    }

    // ───────────── SENDING ─────────────

    public void sendDirect(String targetMac, String myMac, String message) {
        byte[] senderId = macToBytes(myMac);
        byte[] targetId = macToBytes(targetMac);

        List<byte[]> packets = PacketProtocol.buildPackets(
                BleConstants.TYPE_DM, senderId, targetId, message);

        writePackets(targetMac, packets);
    }

    public void sendGroup(String myMac, String message) {
        byte[] senderId = macToBytes(myMac);

        List<byte[]> packets = PacketProtocol.buildPackets(
                BleConstants.TYPE_GROUP,
                senderId,
                PacketProtocol.BROADCAST_ID,
                message);

        for (String mac : activeConnections.keySet()) {
            writePackets(mac, packets);
        }
    }

    private void writePackets(String mac, List<byte[]> packets) {
        RxBleConnection conn = activeConnections.get(mac);
        if (conn == null) return;

        Observable.fromIterable(packets)
                .concatMap(packet ->
                        conn.writeCharacteristic(
                                        UUID.fromString(BleConstants.CHAR_RX_UUID),
                                        packet)
                                .delay(50, TimeUnit.MILLISECONDS)
                                .toObservable())
                .subscribeOn(Schedulers.io())
                .subscribe(
                        written -> Log.d("BLE", "Sent to " + mac),
                        err -> Log.e("BLE", "Write error: " + err.getMessage()));
    }

    // ───────────── INCOMING ─────────────

    private void handleIncoming(String senderMac, byte[] packet) {

        if (packet.length == 0) return;

        byte type = packet[0];

        if (type == BleConstants.TYPE_CHUNK ||
                type == BleConstants.TYPE_CHUNK_END ||
                type == BleConstants.TYPE_DM ||
                type == BleConstants.TYPE_GROUP) {

            chunkBuffers.computeIfAbsent(senderMac, k -> new ArrayList<>()).add(packet);

            String assembled = PacketProtocol.reassemble(chunkBuffers.get(senderMac));

            if (assembled != null) {
                chunkBuffers.remove(senderMac);

                boolean isGroup = PacketProtocol.isGroup(packet);

                incomingMessages.postValue(
                        new IncomingMessage(senderMac, assembled, isGroup));

                sendAck(senderMac);
            }
        }
    }

    private void sendAck(String mac) {
        RxBleConnection conn = activeConnections.get(mac);
        if (conn == null) return;

        byte[] ack = {BleConstants.TYPE_ACK, 0x01};

        conn.writeCharacteristic(
                        UUID.fromString(BleConstants.CHAR_RX_UUID),
                        ack)
                .subscribeOn(Schedulers.io())
                .subscribe(b -> {}, e -> {});
    }

    // ───────────── HELPERS ─────────────

    private byte[] macToBytes(String mac) {
        String[] parts = mac.split(":");
        byte[] result = new byte[6];

        for (int i = 0; i < 6; i++) {
            result[i] = (byte) Integer.parseInt(parts[i], 16);
        }

        return result;
    }

    public LiveData<List<DeviceEntity>> getDiscoveredDevices() {
        return discoveredDevices;
    }

    public LiveData<IncomingMessage> getIncomingMessages() {
        return incomingMessages;
    }

    public Set<String> getConnectedMacs() {
        return activeConnections.keySet();
    }

    public void destroy() {
        disposables.dispose();
    }

    public interface ConnectionCallback {
        void onConnected(String mac);
        void onDisconnected(String mac);
    }

    public static class IncomingMessage {
        public final String senderMac;
        public final String text;
        public final boolean isGroup;

        public IncomingMessage(String mac, String text, boolean group) {
            this.senderMac = mac;
            this.text = text;
            this.isGroup = group;
        }
    }
}