package com.lora.disaster;


import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MessageDao {
    @Insert
    long insert(MessageEntity msg);

    @Query("SELECT * FROM messages WHERE conversationId = :convId ORDER BY timestamp ASC")
    LiveData<List<MessageEntity>> getMessages(String convId);

    @Query("UPDATE messages SET acked = 1 WHERE conversationId = :convId AND isOutgoing = 1")
    void markAllAcked(String convId);

    @Query("SELECT * FROM messages WHERE conversationId = 'GROUP' ORDER BY timestamp ASC")
    LiveData<List<MessageEntity>> getGroupMessages();
}