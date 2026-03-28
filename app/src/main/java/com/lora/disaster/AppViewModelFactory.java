package com.lora.disaster;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

public class AppViewModelFactory implements ViewModelProvider.Factory {

    private final Application application;
    private final BleManager bleManager;
    private final AppDatabase database;

    public AppViewModelFactory(Application application) {
        this.application = application;
        this.bleManager  = ((App) application).getBleManager();
        this.database    = ((App) application).getDatabase();
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {

        if (modelClass.isAssignableFrom(DiscoveryViewModel.class)) {
            return (T) new DiscoveryViewModel(application, bleManager, database);
        }
        if (modelClass.isAssignableFrom(ConversationsViewModel.class)) {
            return (T) new ConversationsViewModel(application, bleManager, database);
        }
        if (modelClass.isAssignableFrom(ChatViewModel.class)) {
            return (T) new ChatViewModel(application, bleManager, database);
        }
        if (modelClass.isAssignableFrom(AiChatViewModel.class)) {
            return (T) new AiChatViewModel(application);
        }
        throw new IllegalArgumentException("Unknown ViewModel: " + modelClass.getName());
    }
}