package com.lora.disaster;


import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "messages")
public class MessageEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String conversationId;   // MAC for DM, "GROUP" for broadcast
    public String senderMac;
    public String text;
    public long timestamp;
    public boolean isOutgoing;
    public boolean acked;           // true once ACK received
    public boolean isGroup;
}