package com.lora.disaster;

public class PromptBuilder {

    private final EmbedService embedService;
    private final VectorStore vectorStore;

    public PromptBuilder(EmbedService embed, VectorStore store) {
        this.embedService = embed;
        this.vectorStore  = store;
    }

    public String build(String userQuery) {
        // Stub — returns plain query until RAG pipeline is ready
        return userQuery;
    }
}