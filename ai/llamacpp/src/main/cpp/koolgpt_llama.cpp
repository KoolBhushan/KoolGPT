#include <jni.h>
#include <algorithm>
#include <cstdlib>
#include <mutex>
#include <sstream>
#include <string>
#include <unistd.h>
#include <vector>

#include "common.h"
#include "koolgpt_logging.h"
#include "llama.h"
#include "sampling.h"

namespace {

constexpr int kBatchSize = 512;
constexpr int kOverflowHeadroom = 4;

std::mutex g_native_mutex;
bool g_backend_initialized = false;

llama_model *g_model = nullptr;
llama_context *g_context = nullptr;
common_batch g_batch;
common_sampler *g_sampler = nullptr;

llama_pos g_current_pos = 0;
int g_context_size = 0;
std::string g_cached_utf8_bytes;

void free_sampler_locked() {
    if (g_sampler) {
        common_sampler_free(g_sampler);
        g_sampler = nullptr;
    }
}

void unload_all_locked() {
    free_sampler_locked();
    g_batch = common_batch();
    if (g_context) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
    g_current_pos = 0;
    g_context_size = 0;
    g_cached_utf8_bytes.clear();
}

bool is_valid_utf8(const char *str) {
    if (!str) return true;
    const auto *bytes = reinterpret_cast<const unsigned char *>(str);
    while (*bytes != 0x00) {
        int num = 1;
        if ((*bytes & 0x80) == 0x00) num = 1;
        else if ((*bytes & 0xE0) == 0xC0) num = 2;
        else if ((*bytes & 0xF0) == 0xE0) num = 3;
        else if ((*bytes & 0xF8) == 0xF0) num = 4;
        else return false;

        bytes++;
        for (int i = 1; i < num; ++i) {
            if ((*bytes & 0xC0) != 0x80) return false;
            bytes++;
        }
    }
    return true;
}

} // namespace

extern "C"
JNIEXPORT void JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeInit(
    JNIEnv *env,
    jobject /*thiz*/,
    jstring native_lib_dir,
    jstring opencl_cache_dir
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    if (g_backend_initialized) return;

    const char *cache_dir = env->GetStringUTFChars(opencl_cache_dir, nullptr);
    if (cache_dir) {
        setenv("GGML_OPENCL_KERNEL_CACHE_DIR", cache_dir, 1);
        LOGi("OpenCL kernel cache dir set to %s", cache_dir);
        env->ReleaseStringUTFChars(opencl_cache_dir, cache_dir);
    }

    llama_log_set(koolgpt_android_log_callback, nullptr);

    const char *dir = env->GetStringUTFChars(native_lib_dir, nullptr);
    if (dir) {
        LOGi("Loading ggml backends from %s", dir);
        ggml_backend_load_all_from_path(dir);
        env->ReleaseStringUTFChars(native_lib_dir, dir);
    }

    llama_backend_init();
    g_backend_initialized = true;
    LOGi("llama_backend_init completed");
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeLoadModel(
    JNIEnv *env,
    jobject /*thiz*/,
    jstring jmodel_path,
    jint context_size,
    jint thread_count,
    jint gpu_layers
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    unload_all_locked();

    const char *model_path = env->GetStringUTFChars(jmodel_path, nullptr);
    if (!model_path) return 1;

    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = std::max(0, static_cast<int>(gpu_layers));

    LOGi("Loading GGUF model from %s (n_gpu_layers=%d)", model_path, model_params.n_gpu_layers);
    llama_model *model = llama_model_load_from_file(model_path, model_params);
    env->ReleaseStringUTFChars(jmodel_path, model_path);

    if (!model) {
        LOGe("llama_model_load_from_file failed");
        return 2;
    }

    const int online_cpus = std::max(1, static_cast<int>(sysconf(_SC_NPROCESSORS_ONLN)));
    const int threads = std::clamp(static_cast<int>(thread_count), 1, online_cpus);

    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = std::max(256, static_cast<int>(context_size));
    ctx_params.n_batch = kBatchSize;
    ctx_params.n_ubatch = kBatchSize;
    ctx_params.n_threads = threads;
    ctx_params.n_threads_batch = threads;

    llama_context *context = llama_init_from_model(model, ctx_params);
    if (!context) {
        LOGe("llama_init_from_model failed");
        llama_model_free(model);
        return 3;
    }

    g_model = model;
    g_context = context;
    g_batch = common_batch(context);
    g_context_size = static_cast<int>(llama_n_ctx(context));
    g_current_pos = 0;
    LOGi("Model loaded successfully (n_ctx=%d, threads=%d)", g_context_size, threads);
    return 0;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeCreateSampler(
    JNIEnv * /*env*/,
    jobject /*thiz*/,
    jfloat temperature,
    jfloat top_p,
    jint top_k,
    jfloat repeat_penalty
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    if (!g_model) return 1;

    free_sampler_locked();
    common_params_sampling sparams;
    sparams.temp = temperature;
    sparams.top_p = top_p;
    sparams.top_k = top_k;
    sparams.penalty_repeat = repeat_penalty;

    g_sampler = common_sampler_init(g_model, sparams);
    return g_sampler ? 0 : 2;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeEvalPrompt(
    JNIEnv *env,
    jobject /*thiz*/,
    jstring jprompt
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    if (!g_context || !g_model) return 1;

    const char *raw_prompt = env->GetStringUTFChars(jprompt, nullptr);
    if (!raw_prompt) return 2;
    std::string prompt(raw_prompt);
    env->ReleaseStringUTFChars(jprompt, raw_prompt);

    llama_memory_clear(llama_get_memory(g_context), false);
    g_current_pos = 0;
    g_cached_utf8_bytes.clear();

    auto tokens = common_tokenize(g_context, prompt, /*add_special=*/true, /*parse_special=*/true);
    const int max_tokens = std::max(1, g_context_size - kOverflowHeadroom);
    if (static_cast<int>(tokens.size()) > max_tokens) {
        const size_t drop = tokens.size() - static_cast<size_t>(max_tokens);
        tokens.erase(tokens.begin(), tokens.begin() + static_cast<std::ptrdiff_t>(drop));
        LOGw("Prompt truncated to fit context (%d tokens)", max_tokens);
    }

    for (size_t i = 0; i < tokens.size(); i += kBatchSize) {
        const size_t chunk = std::min(static_cast<size_t>(kBatchSize), tokens.size() - i);
        g_batch.clear();
        for (size_t j = 0; j < chunk; ++j) {
            const bool want_logit = (i + j == tokens.size() - 1);
            g_batch.add(tokens[i + j], g_current_pos + static_cast<llama_pos>(j), 0, want_logit);
        }
        if (llama_process(g_context, LLAMA_PROCESS_TYPE_DECODE, g_batch.get()) != 0) {
            LOGe("llama_process failed during prompt eval");
            return 3;
        }
        g_current_pos += static_cast<llama_pos>(chunk);
    }

    return 0;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeGenerateNextToken(
    JNIEnv *env,
    jobject /*thiz*/
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    if (!g_context || !g_model || !g_sampler) return nullptr;

    if (g_current_pos >= g_context_size - kOverflowHeadroom) {
        LOGw("Context window limit reached (%d)", g_context_size);
        return nullptr;
    }

    const llama_token next_token = common_sampler_sample(g_sampler, g_context, -1);
    common_sampler_accept(g_sampler, next_token, true);

    if (llama_vocab_is_eog(llama_model_get_vocab(g_model), next_token)) {
        return nullptr;
    }

    g_batch.clear();
    g_batch.add(next_token, g_current_pos, 0, true);
    if (llama_process(g_context, LLAMA_PROCESS_TYPE_DECODE, g_batch.get()) != 0) {
        LOGe("llama_process failed during token generation");
        return nullptr;
    }
    g_current_pos++;

    g_cached_utf8_bytes += common_token_to_piece(g_context, next_token);
    if (is_valid_utf8(g_cached_utf8_bytes.c_str())) {
        jstring out = env->NewStringUTF(g_cached_utf8_bytes.c_str());
        g_cached_utf8_bytes.clear();
        return out;
    }
    return env->NewStringUTF("");
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeGetActiveBackend(
    JNIEnv *env,
    jobject /*thiz*/
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    std::ostringstream ss;
    bool first = true;
    for (size_t i = 0; i < ggml_backend_reg_count(); ++i) {
        auto *reg = ggml_backend_reg_get(i);
        const char *name = ggml_backend_reg_name(reg);
        if (name) {
            if (!first) ss << ",";
            ss << name;
            first = false;
        }
    }
    const std::string result = ss.str().empty() ? "CPU" : ss.str();
    return env->NewStringUTF(result.c_str());
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeGetContextSize(
    JNIEnv * /*env*/,
    jobject /*thiz*/
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    return g_context_size;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeUnload(
    JNIEnv * /*env*/,
    jobject /*thiz*/
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    unload_all_locked();
    LOGi("Native model and context unloaded");
}

extern "C"
JNIEXPORT void JNICALL
Java_com_koolgpt_ai_llamacpp_LlamaCppNativeBridge_nativeShutdown(
    JNIEnv * /*env*/,
    jobject /*thiz*/
) {
    std::lock_guard<std::mutex> lock(g_native_mutex);
    unload_all_locked();
    if (g_backend_initialized) {
        llama_backend_free();
        g_backend_initialized = false;
    }
}
