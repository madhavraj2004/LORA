package com.lora.disaster;

import android.content.Context;

public class EmbedService {

    public EmbedService(Context context) {
        // Stub — real MiniLM ONNX integration goes here
    }

    public float[] embed(String text) {
        // Return a zeroed 384-dim vector as placeholder
        return new float[384];
    }

    public void close() {}
}