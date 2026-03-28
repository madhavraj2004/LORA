package com.lora.disaster;

import android.app.Application;
import android.bluetooth.BluetoothAdapter;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

public class ChatViewModel extends AndroidViewModel {

    private final ConversationRepository repository;
    private String conversationId;

    public ChatViewModel(Application app, BleManager ble, AppDatabase db) {
        super(app);
        this.repository = new ConversationRepository(app, ble, db);
    }

    public void setConversationId(String id) {
        this.conversationId = id;
        repository.markRead(id);
    }

    public LiveData<List<MessageEntity>> getMessages() {
        return repository.getMessages(conversationId);
    }

    public void sendMessage(String text) {
        if ("GROUP".equals(conversationId)) {
            repository.sendGroup(text);
        } else {
            repository.sendDirect(conversationId, text);
        }
    }

    public void sendToGroup(String text) {
        repository.sendGroup(text);
    }

    public LiveData<List<ConversationEntity>> getAllConversations() {
        return repository.getAllConversations();
    }

    public void markRead(String convId) {
        repository.markRead(convId);
    }
}