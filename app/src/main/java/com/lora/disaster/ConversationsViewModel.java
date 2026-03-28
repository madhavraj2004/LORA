package com.lora.disaster;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;

public class ConversationsViewModel extends AndroidViewModel {

    private final ConversationRepository repository;
    private final BleManager bleManager;
    private final MutableLiveData<Integer> connectedCount =
            new MutableLiveData<>(0);

    public ConversationsViewModel(Application app, BleManager ble, AppDatabase db) {
        super(app);
        this.bleManager   = ble;
        this.repository   = new ConversationRepository(app, ble, db);

        // Keep connected count updated
        ble.getDiscoveredDevices().observeForever(list ->
                connectedCount.postValue(ble.getConnectedMacs().size()));

        ensureAiConversation();
        ensureGroupConversation();
    }

    public LiveData<List<ConversationEntity>> getAllConversations() {
        return repository.getAllConversations();
    }

    public int getConnectedCount() {
        return bleManager.getConnectedMacs().size();
    }

    public LiveData<Integer> getConnectedCount$() { return connectedCount; }

    // Creates the permanent AI and GROUP rows if not already in DB
    public void ensureAiConversation() {
        repository.ensureConversation("AI", "Disaster AI",
                "Ask me anything about disaster safety");
    }

    public void ensureGroupConversation() {
        repository.ensureConversation("GROUP", "Group broadcast",
                "Send to all connected devices");
    }
}