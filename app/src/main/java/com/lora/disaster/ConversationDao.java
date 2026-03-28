package com.lora.disaster;


import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ConversationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(ConversationEntity conv);

    @Query("SELECT * FROM conversations ORDER BY lastTimestamp DESC")
    LiveData<List<ConversationEntity>> getAllConversations();

    @Query("SELECT * FROM conversations WHERE conversationId = :id LIMIT 1")
    ConversationEntity getById(String id);

    @Query("UPDATE conversations SET unreadCount = 0 WHERE conversationId = :id")
    void clearUnread(String id);

    @Query("UPDATE conversations SET lastMessage = :msg, lastTimestamp = :ts " +
            "WHERE conversationId = :id")
    void updateLast(String id, String msg, long ts);
}