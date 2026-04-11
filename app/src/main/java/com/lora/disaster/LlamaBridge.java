package com.lora.disaster;

public class LlamaBridge {

    static {
        System.loadLibrary("ggml-base");
        System.loadLibrary("ggml");
        System.loadLibrary("ggml-cpu");
        System.loadLibrary("mtmd");
        System.loadLibrary("llama");
        System.loadLibrary("lora_ai");
    }

    public static native long loadModel(String modelPath, int nCtx, int nThreads);
    public static native void freeModel(long ctxPtr);
    public static native String infer(long ctxPtr, String prompt, int maxTokens,
                                      float temperature, TokenCallback cb);

    public interface TokenCallback {
        void onToken(String token);
    }
}