package com.lora.disaster;


import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "conversations")
public class ConversationEntity {
    @PrimaryKey
    @NonNull
    public String conversationId = "";  // MAC or "GROUP"

    public String displayName;
    public String lastMessage;
    public long lastTimestamp;
    public int unreadCount;
    public boolean isGroup;
}