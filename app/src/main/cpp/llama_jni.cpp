#include <jni.h>
#include <string>
#include <vector>
#include <cstring>
#include <android/log.h>
#include "llama.h"

#define LOG_TAG "LlamaJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_lora_disaster_LlamaBridge_loadModel(
        JNIEnv *env, jclass clazz,
        jstring modelPath, jint nCtx, jint nThreads) {

    llama_backend_init();

    const char *path = env->GetStringUTFChars(modelPath, nullptr);
    LOGI("Loading model: %s", path);

    llama_model_params mparams = llama_model_default_params();
    mparams.n_gpu_layers = 0;

    llama_model *model = llama_model_load_from_file(path, mparams);
    env->ReleaseStringUTFChars(modelPath, path);

    if (!model) {
        LOGE("Failed to load model");
        return 0;
    }

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx     = (uint32_t) nCtx;
    cparams.n_threads = (uint32_t) nThreads;
    cparams.n_batch   = 512;

    llama_context *ctx = llama_init_from_model(model, cparams);
    if (!ctx) {
        LOGE("Failed to create context");
        llama_model_free(model);
        return 0;
    }

    LOGI("Model loaded. n_ctx=%d threads=%d", nCtx, nThreads);
    return (jlong)(uintptr_t) ctx;
}

JNIEXPORT void JNICALL
Java_com_lora_disaster_LlamaBridge_freeModel(
        JNIEnv *env, jclass clazz, jlong ctxPtr) {

    if (ctxPtr == 0) return;
    llama_context *ctx    = (llama_context *)(uintptr_t) ctxPtr;
    llama_model   *model  = const_cast<llama_model*>(llama_get_model(ctx));
    llama_free(ctx);
    if (model) llama_model_free(model);
    llama_backend_free();
    LOGI("Model freed");
}

JNIEXPORT jstring JNICALL
Java_com_lora_disaster_LlamaBridge_infer(
        JNIEnv *env, jclass clazz,
        jlong ctxPtr, jstring jprompt,
        jint maxTokens, jfloat temperature,
        jobject callbackObj) {

    if (ctxPtr == 0) {
        return env->NewStringUTF("[Error: model not loaded]");
    }

    llama_context     *ctx   = (llama_context *)(uintptr_t) ctxPtr;
    const llama_model *model = llama_get_model(ctx);
    const llama_vocab *vocab = llama_model_get_vocab(model);

    const char *prompt_chars = env->GetStringUTFChars(jprompt, nullptr);
    std::string prompt_str(prompt_chars);
    env->ReleaseStringUTFChars(jprompt, prompt_chars);

    // Tokenize — first call with null to get count
    int n_tokens = -llama_tokenize(
            vocab,
            prompt_str.c_str(),
            (int32_t) prompt_str.size(),
            nullptr, 0, true, true);

    if (n_tokens <= 0) {
        return env->NewStringUTF("[Error: tokenization failed]");
    }

    std::vector<llama_token> tokens(n_tokens);
    llama_tokenize(
            vocab,
            prompt_str.c_str(),
            (int32_t) prompt_str.size(),
            tokens.data(),
            (int32_t) tokens.size(),
            true, true);

    // Clear KV cache for fresh generation
    llama_memory_clear(llama_get_memory(ctx), false);

    // Encode prompt
    llama_batch batch = llama_batch_get_one(tokens.data(), (int32_t) tokens.size());
    if (llama_decode(ctx, batch) != 0) {
        return env->NewStringUTF("[Error: prompt decode failed]");
    }

    // Get Java callback method
    jclass    cbClass = env->GetObjectClass(callbackObj);
    jmethodID onTok   = env->GetMethodID(cbClass, "onToken",
                                         "(Ljava/lang/String;)V");

    // Build sampler
    llama_sampler *sampler = llama_sampler_chain_init(
            llama_sampler_chain_default_params());
    llama_sampler_chain_add(sampler,
                            llama_sampler_init_temp((float) temperature));
    llama_sampler_chain_add(sampler,
                            llama_sampler_init_dist(12345));

    // Generate tokens one by one
    std::string result;

    for (int i = 0; i < (int) maxTokens; i++) {
        llama_token tok = llama_sampler_sample(sampler, ctx, -1);

        // Check end-of-generation
        if (llama_vocab_is_eog(vocab, tok)) break;

        // Convert token to text piece
        char piece[256];
        int  len = llama_token_to_piece(vocab, tok, piece, sizeof(piece), 0, false);

        if (len > 0) {
            piece[len] = '\0';
            result    += piece;

            jstring jtok = env->NewStringUTF(piece);
            env->CallVoidMethod(callbackObj, onTok, jtok);
            env->DeleteLocalRef(jtok);
        }

        llama_sampler_accept(sampler, tok);

        // Decode next token
        llama_batch next = llama_batch_get_one(&tok, 1);
        if (llama_decode(ctx, next) != 0) break;
    }

    llama_sampler_free(sampler);
    return env->NewStringUTF(result.c_str());
}

} // extern "C"