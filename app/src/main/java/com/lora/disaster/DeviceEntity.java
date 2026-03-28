package com.lora.disaster;


import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "devices")
public class DeviceEntity {
    @PrimaryKey
    @NonNull
    public String mac = "";

    public String name;
    public int rssi;
    public long lastSeen;
    public boolean isConnected;
}