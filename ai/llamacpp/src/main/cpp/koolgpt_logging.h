#pragma once

#include <android/log.h>
#include "ggml.h"

#ifndef KOOLGPT_LOG_TAG
#define KOOLGPT_LOG_TAG "KoolGPT-Llama"
#endif

#define LOGd(...) __android_log_print(ANDROID_LOG_DEBUG, KOOLGPT_LOG_TAG, __VA_ARGS__)
#define LOGi(...) __android_log_print(ANDROID_LOG_INFO, KOOLGPT_LOG_TAG, __VA_ARGS__)
#define LOGw(...) __android_log_print(ANDROID_LOG_WARN, KOOLGPT_LOG_TAG, __VA_ARGS__)
#define LOGe(...) __android_log_print(ANDROID_LOG_ERROR, KOOLGPT_LOG_TAG, __VA_ARGS__)

static inline int koolgpt_android_log_prio(enum ggml_log_level level) {
    switch (level) {
        case GGML_LOG_LEVEL_ERROR: return ANDROID_LOG_ERROR;
        case GGML_LOG_LEVEL_WARN:  return ANDROID_LOG_WARN;
        case GGML_LOG_LEVEL_INFO:  return ANDROID_LOG_INFO;
        case GGML_LOG_LEVEL_DEBUG: return ANDROID_LOG_DEBUG;
        default:                   return ANDROID_LOG_DEFAULT;
    }
}

static inline void koolgpt_android_log_callback(
    enum ggml_log_level level,
    const char *text,
    void * /*user_data*/
) {
    if (!text) return;
    __android_log_write(koolgpt_android_log_prio(level), KOOLGPT_LOG_TAG, text);
}
