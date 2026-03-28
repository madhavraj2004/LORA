package com.lora.disaster;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;

public class VectorStore {

    public void loadFromAssets(Context ctx,
                               String indexFile,
                               String chunksFile) {
        // Stub — loads FAISS index from assets once built
    }

    public List<String> retrieve(float[] queryVec, int topK) {
        // Stub — returns empty context until real index is loaded
        return new ArrayList<>();
    }
}