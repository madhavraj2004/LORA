package com.lora.disaster;


import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

public class ConversationsViewModelFactory implements ViewModelProvider.Factory {
    private final Application application;
    private final BleManager bleManager;
    private final AppDatabase database;

    public ConversationsViewModelFactory(Application application, BleManager bleManager, AppDatabase database) {
        this.application = application;
        this.bleManager = bleManager;
        this.database = database;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(ConversationsViewModel.class)) {
            return (T) new ConversationsViewModel(application, bleManager, database);
        }
        throw new IllegalArgumentException("Unknown ViewModel class");
    }
}