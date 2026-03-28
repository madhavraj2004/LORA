package com.lora.disaster;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DeviceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(DeviceEntity device);

    @Query("SELECT * FROM devices ORDER BY lastSeen DESC")
    LiveData<List<DeviceEntity>> getAllDevices();

    @Query("UPDATE devices SET isConnected = :connected WHERE mac = :mac")
    void setConnected(String mac, boolean connected);

    @Query("SELECT * FROM devices WHERE isConnected = 1")
    List<DeviceEntity> getConnectedDevices();
}