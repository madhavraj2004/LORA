package com.lora.disaster;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.util.function.Consumer;

public class AiChatViewModel extends AndroidViewModel {

    private final MutableLiveData<String>  streamingText = new MutableLiveData<>("");
    private final MutableLiveData<Boolean> isLoading     = new MutableLiveData<>(false);
    private final MutableLiveData<String>  errorMsg      = new MutableLiveData<>();
    private final MutableLiveData<Boolean> modelReady    = new MutableLiveData<>(false);
    private final MutableLiveData<String>  statusText    = new MutableLiveData<>("Starting AI...");

    private final StringBuilder streamBuffer = new StringBuilder();
    private LlmService llmService;
    private boolean    serviceBound = false;

    public AiChatViewModel(Application app) { super(app); }

    public void onServiceBound(LlmService service) {
        this.llmService  = service;
        this.serviceBound = true;

        if (service.isModelLoaded()) {
            modelReady.setValue(true);
            statusText.setValue("Phi-3 · ready · RAG active");
        } else {
            initModel();
        }
    }

    public void onServiceUnbound() {
        this.llmService   = null;
        this.serviceBound = false;
        modelReady.setValue(false);
    }

    private void initModel() {
        if (llmService == null) return;
        isLoading.setValue(true);
        statusText.setValue("Loading Phi-3 model...");

        llmService.initModel(
                () -> {
                    isLoading.setValue(false);
                    modelReady.setValue(true);
                    statusText.setValue("Phi-3 · ready · RAG active");
                },
                err -> {
                    if (err.startsWith("__status__")) {
                        statusText.setValue(err.replace("__status__", ""));
                    } else {
                        isLoading.setValue(false);
                        errorMsg.setValue(err);
                        statusText.setValue("AI error: " + err);
                    }
                });
    }

    public void ask(String query) {
        if (!serviceBound || llmService == null) {
            errorMsg.setValue("AI service not connected");
            return;
        }
        if (!Boolean.TRUE.equals(modelReady.getValue())) {
            errorMsg.setValue("Model still loading, please wait");
            return;
        }

        isLoading.setValue(true);
        streamBuffer.setLength(0);
        streamingText.setValue("");

        llmService.infer(
                query,
                token -> {
                    streamBuffer.append(token);
                    streamingText.setValue(streamBuffer.toString());
                },
                () -> {
                    isLoading.setValue(false);
                    streamingText.setValue(streamBuffer.toString() + "\u0000");
                },
                err -> {
                    isLoading.setValue(false);
                    errorMsg.setValue(err);
                });
    }

    public LiveData<String>  getStreamingText() { return streamingText; }
    public LiveData<Boolean> getIsLoading()     { return isLoading; }
    public LiveData<String>  getError()         { return errorMsg; }
    public LiveData<Boolean> getModelReady()    { return modelReady; }
    public LiveData<String>  getStatusText()    { return statusText; }
}