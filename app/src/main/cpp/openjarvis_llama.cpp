#include <android/log.h>
#include <jni.h>
#include <algorithm>
#include <atomic>
#include <cstring>
#include <mutex>
#include <string>
#include <vector>

#include "llama.h"

#define LOG_TAG "OpenJarvisLlama"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {
std::mutex g_mutex;
llama_model * g_model = nullptr;
llama_context * g_ctx = nullptr;
std::atomic<bool> g_stop_requested{false};
std::atomic<bool> g_backend_ready{false};
std::string g_last_error;

void set_error(const std::string & msg) {
    g_last_error = msg;
    LOGE("%s", msg.c_str());
}

void unload_locked() {
    if (g_ctx) {
        llama_free(g_ctx);
        g_ctx = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
}

void llama_log_cb(ggml_log_level level, const char * text, void *) {
    if (level == GGML_LOG_LEVEL_ERROR) {
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "%s", text);
    } else if (level == GGML_LOG_LEVEL_WARN) {
        __android_log_print(ANDROID_LOG_WARN, LOG_TAG, "%s", text);
    }
}

// Check if accumulated UTF-8 bytes end cleanly (no incomplete multi-byte char)
bool has_complete_utf8(const std::string & s) {
    if (s.empty()) return false;
    int len = static_cast<int>(s.size());
    int cont = 0;
    int i = len - 1;
    while (i >= 0 && (static_cast<unsigned char>(s[i]) & 0xC0) == 0x80) {
        cont++;
        i--;
    }
    if (i < 0) return false;
    unsigned char lead = static_cast<unsigned char>(s[i]);
    int expected = 1;
    if ((lead & 0xE0) == 0xC0) expected = 2;
    else if ((lead & 0xF0) == 0xE0) expected = 3;
    else if ((lead & 0xF8) == 0xF0) expected = 4;
    return (cont + 1) >= expected;
}
} // namespace

extern "C" JNIEXPORT void JNICALL
Java_edu_stanford_openjarvis_android_data_local_LocalLlamaRuntime_nativeInit(
        JNIEnv *, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_backend_ready.load()) {
        llama_log_set(llama_log_cb, nullptr);
        llama_backend_init();
        g_backend_ready.store(true);
        LOGI("llama.cpp backend initialized");
    }
}

extern "C" JNIEXPORT jboolean JNICALL
Java_edu_stanford_openjarvis_android_data_local_LocalLlamaRuntime_nativeLoadModel(
        JNIEnv * env, jobject, jstring jpath, jint nCtx, jint nThreads) {
    std::lock_guard<std::mutex> lock(g_mutex);
    unload_locked();
    g_last_error.clear();

    if (!g_backend_ready.load()) {
        llama_log_set(llama_log_cb, nullptr);
        llama_backend_init();
        g_backend_ready.store(true);
    }

    const char * path = env->GetStringUTFChars(jpath, nullptr);
    if (!path) {
        set_error("Invalid model path pointer");
        return JNI_FALSE;
    }

    llama_model_params mparams = llama_model_default_params();
    mparams.load_mode = LLAMA_LOAD_MODE_MMAP;
    LOGI("Loading GGUF model: %s (ctx=%d, threads=%d)", path, nCtx, nThreads);

    llama_model * model = llama_model_load_from_file(path, mparams);
    env->ReleaseStringUTFChars(jpath, path);

    if (!model) {
        set_error("llama_model_load_from_file failed. Verify the GGUF file is complete, uncorrupted, and fits in RAM.");
        return JNI_FALSE;
    }

    int safe_ctx = std::clamp(static_cast<int>(nCtx), 512, 8192);
    int safe_threads = std::clamp(static_cast<int>(nThreads), 1, 8);

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = static_cast<uint32_t>(safe_ctx);
    cparams.n_batch = static_cast<uint32_t>(std::min(512, safe_ctx));
    cparams.n_ubatch = cparams.n_batch;
    cparams.n_threads = safe_threads;
    cparams.n_threads_batch = safe_threads;
    cparams.abort_callback = [](void *) -> bool { return g_stop_requested.load(); };
    cparams.abort_callback_data = nullptr;

    llama_context * ctx = llama_init_from_model(model, cparams);
    if (!ctx) {
        llama_model_free(model);
        set_error("llama_init_from_model failed. Try reducing context size or freeing device RAM.");
        return JNI_FALSE;
    }

    g_model = model;
    g_ctx = ctx;
    LOGI("Model loaded successfully");
    return JNI_TRUE;
}

extern "C" JNIEXPORT void JNICALL
Java_edu_stanford_openjarvis_android_data_local_LocalLlamaRuntime_nativeUnloadModel(
        JNIEnv *, jobject) {
    g_stop_requested.store(true);
    std::lock_guard<std::mutex> lock(g_mutex);
    unload_locked();
    g_stop_requested.store(false);
    LOGI("Model unloaded");
}

extern "C" JNIEXPORT void JNICALL
Java_edu_stanford_openjarvis_android_data_local_LocalLlamaRuntime_nativeStop(
        JNIEnv *, jobject) {
    g_stop_requested.store(true);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_edu_stanford_openjarvis_android_data_local_LocalLlamaRuntime_nativeIsLoaded(
        JNIEnv *, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    return (g_model != nullptr && g_ctx != nullptr) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_edu_stanford_openjarvis_android_data_local_LocalLlamaRuntime_nativeSystemInfo(
        JNIEnv * env, jobject) {
    const char * info = llama_print_system_info();
    return env->NewStringUTF(info ? info : "llama.cpp CPU");
}

extern "C" JNIEXPORT jstring JNICALL
Java_edu_stanford_openjarvis_android_data_local_LocalLlamaRuntime_nativeLastError(
        JNIEnv * env, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    return env->NewStringUTF(g_last_error.c_str());
}

extern "C" JNIEXPORT jint JNICALL
Java_edu_stanford_openjarvis_android_data_local_LocalLlamaRuntime_nativeGenerate(
        JNIEnv * env, jobject, jstring jprompt, jint maxTokens, jfloat temperature, jobject callback) {
    std::lock_guard<std::mutex> lock(g_mutex);
    g_last_error.clear();
    g_stop_requested.store(false);

    if (!g_model || !g_ctx) {
        set_error("No local model is loaded.");
        return -1;
    }

    const llama_vocab * vocab = llama_model_get_vocab(g_model);
    if (!vocab) {
        set_error("Failed to retrieve model vocabulary.");
        return -1;
    }

    jclass cbClass = env->GetObjectClass(callback);
    jmethodID onToken = env->GetMethodID(cbClass, "onToken", "(Ljava/lang/String;)V");
    if (!onToken) {
        set_error("JNI callback method onToken missing.");
        return -1;
    }

    const char * prompt_c = env->GetStringUTFChars(jprompt, nullptr);
    std::string prompt(prompt_c ? prompt_c : "");
    if (prompt_c) env->ReleaseStringUTFChars(jprompt, prompt_c);

    // Clear KV cache for clean deterministic turn
    llama_memory_t mem = llama_get_memory(g_ctx);
    if (mem) llama_memory_clear(mem, true);

    const int n_ctx = static_cast<int>(llama_n_ctx(g_ctx));
    const int n_prompt_est = -llama_tokenize(
            vocab, prompt.c_str(), static_cast<int32_t>(prompt.size()), nullptr, 0, true, true);
    if (n_prompt_est <= 0) {
        set_error("Prompt tokenization failed.");
        return -2;
    }

    std::vector<llama_token> tokens(n_prompt_est);
    int n_prompt = llama_tokenize(
            vocab, prompt.c_str(), static_cast<int32_t>(prompt.size()),
            tokens.data(), static_cast<int32_t>(tokens.size()), true, true);
    if (n_prompt < 0) {
        set_error("Prompt tokenization overflow.");
        return -2;
    }
    tokens.resize(n_prompt);

    if (n_prompt >= n_ctx - 16) {
        // Keep the tail of the prompt if it exceeds context window
        int keep = std::max(64, n_ctx / 2);
        tokens.erase(tokens.begin(), tokens.end() - keep);
        n_prompt = static_cast<int>(tokens.size());
    }

    // Evaluate prompt in chunks of 256 tokens for low memory spikes
    const int chunk = 256;
    for (int pos = 0; pos < n_prompt; pos += chunk) {
        if (g_stop_requested.load()) return 0;
        int n_eval = std::min(chunk, n_prompt - pos);
        llama_batch batch = llama_batch_get_one(tokens.data() + pos, n_eval);
        if (llama_decode(g_ctx, batch) != 0) {
            set_error("llama_decode failed during prompt prefill.");
            return -3;
        }
    }

    auto sparams = llama_sampler_chain_default_params();
    llama_sampler * smpl = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(smpl, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(smpl, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(smpl, llama_sampler_init_temp(std::max(0.05f, static_cast<float>(temperature))));
    llama_sampler_chain_add(smpl, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    jclass strClass = env->FindClass("java/lang/String");
    jmethodID strCtor = env->GetMethodID(strClass, "<init>", "([BLjava/lang/String;)V");
    jstring utf8Name = env->NewStringUTF("UTF-8");

    auto emit_utf8 = [&](const std::string & s) -> bool {
        if (s.empty()) return true;
        jbyteArray arr = env->NewByteArray(static_cast<jsize>(s.size()));
        if (!arr) return false;
        env->SetByteArrayRegion(arr, 0, static_cast<jsize>(s.size()),
                                reinterpret_cast<const jbyte *>(s.data()));
        jstring jtok = static_cast<jstring>(env->NewObject(strClass, strCtor, arr, utf8Name));
        env->DeleteLocalRef(arr);
        if (!jtok) return false;
        env->CallVoidMethod(callback, onToken, jtok);
        env->DeleteLocalRef(jtok);
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
            return false;
        }
        return true;
    };

    std::string utf8_buf;
    std::string stop_tail;
    int generated = 0;
    const int limit = std::min(static_cast<int>(maxTokens), std::max(64, n_ctx - n_prompt - 4));
    char piece_buf[256];

    while (generated < limit && !g_stop_requested.load()) {
        llama_token tok = llama_sampler_sample(smpl, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, tok)) break;

        int n_bytes = llama_token_to_piece(vocab, tok, piece_buf, sizeof(piece_buf), 0, false);
        if (n_bytes > 0) {
            utf8_buf.append(piece_buf, static_cast<size_t>(n_bytes));
            stop_tail.append(piece_buf, static_cast<size_t>(n_bytes));
            if (stop_tail.size() > 64) {
                stop_tail.erase(0, stop_tail.size() - 64);
            }
            if (stop_tail.find("<|im_end|>") != std::string::npos ||
                stop_tail.find("<|endoftext|>") != std::string::npos) {
                break;
            }
            if (has_complete_utf8(utf8_buf)) {
                bool ok = emit_utf8(utf8_buf);
                utf8_buf.clear();
                if (!ok) break;
            }
        }

        llama_batch next_batch = llama_batch_get_one(&tok, 1);
        if (llama_decode(g_ctx, next_batch) != 0) {
            if (g_stop_requested.load()) break;
            set_error("llama_decode failed during token generation.");
            env->DeleteLocalRef(utf8Name);
            env->DeleteLocalRef(strClass);
            env->DeleteLocalRef(cbClass);
            llama_sampler_free(smpl);
            return -4;
        }
        generated++;
    }

    if (!utf8_buf.empty() && has_complete_utf8(utf8_buf) && !g_stop_requested.load()) {
        emit_utf8(utf8_buf);
    }

    env->DeleteLocalRef(utf8Name);
    env->DeleteLocalRef(strClass);
    env->DeleteLocalRef(cbClass);
    llama_sampler_free(smpl);
    return generated;
}
