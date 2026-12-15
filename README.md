# KoolGPT

[![Release KoolGPT](https://github.com/KoolBhushan/KoolGPT/actions/workflows/release.yml/badge.svg)](https://github.com/KoolBhushan/KoolGPT/actions/workflows/release.yml)
![Platform](https://img.shields.io/badge/Platform-Android%2010%2B%20(API%2029%2B)-0078D4?logo=android&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Runtime](https://img.shields.io/badge/Runtime-llama.cpp%20(GGUF)-512BD4)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?logo=kotlin&logoColor=white)
[![License](https://img.shields.io/github/license/KoolBhushan/KoolGPT?color=84CC16)](LICENSE)

**KoolGPT** is a private, offline-first personal AI assistant for Android that runs GGUF Large Language Models directly on-device using `llama.cpp`.

## Highlights

- **100% On-Device Inference**: Runs GGUF models locally via C++/JNI and `llama.cpp` (`arm64-v8a` with KleidiAI + OpenMP, plus `x86_64`).
- **Privacy First**: Conversations, prompts, and settings stay on your phone. Zero analytics or telemetry; network access is used only for user-initiated GGUF model downloads.
- **Clean Architecture + MVVM**: Enforced across Gradle modules (`:app`, `:domain`, `:data`, `:ai:api`, `:ai:llamacpp`, `:core:common`, `:core:database`, `:core:preferences`, `:core:ui`).
- **Modern Material 3 UI**: Jetpack Compose with dark/light/system themes, gradient accents, Markdown & code block rendering, streaming responses, stop/cancel, edit & resubmit, and regenerate.
- **Local Persistence**: Room SQLite (`koolgpt.db`) for conversations/messages/models and Jetpack DataStore for settings.
- **Model Manager**: Hugging Face GGUF catalogue with pause/resume (`Range` requests), storage checks (`StatFs`), `"GGUF"` header validation, and safe unloading.
- **Runtime Diagnostics**: Live tracking of active backend, SoC, model load time, time-to-first-token (TTFT), tokens/sec, system RAM, and hardware capability probing.

## Project Structure

```text
KoolGPT/
├── app/                # Jetpack Compose UI, ViewModels, Navigation, Hilt DI, Adaptive Icon
├── core/
│   ├── common/         # Dispatchers & domain error types
│   ├── database/       # Room entities, DAOs, KoolGptDatabase
│   ├── preferences/    # DataStore SettingsDataStore
│   └── ui/             # Material 3 theme, gradients, MarkdownText
├── domain/             # Pure Kotlin models, repositories, InferenceEngine, use cases
├── data/               # Room & DataStore repositories, GgufModelDownloader, ModelCatalogue
├── ai/
│   ├── api/            # ChatTemplateManager, DefaultPromptFormatter, MockInferenceEngine
│   └── llamacpp/       # CMake, JNI bridge (koolgpt_llama.cpp), LlamaCppInferenceEngine
└── docs/               # Architecture, Build, llama.cpp, GPU/NPU Offload Plan, Privacy, Testing
```

## Quick Start

1. **Clone `KoolGPT`** and fetch the pinned `llama.cpp` dependency (`4530d1c`):
   ```bash
   git clone https://github.com/KoolBhushan/KoolGPT.git
   cd KoolGPT
   git init third_party/llama.cpp
   git -C third_party/llama.cpp remote add origin https://github.com/ggml-org/llama.cpp.git
   git -C third_party/llama.cpp fetch --depth 1 origin 4530d1c836d84d77a9956e2f2d7d575cf0ccb0b2
   git -C third_party/llama.cpp checkout FETCH_HEAD
   ```
2. **Prerequisites**: JDK 17, Android SDK (`compileSdk 35`, `minSdk 29`), Android NDK `27.0.12077973`, CMake `3.22.1`.
3. **Build & Test**:
   ```powershell
   .\gradlew.bat :domain:test :ai:api:test :ai:llamacpp:testDebugUnitTest :data:testDebugUnitTest :app:testDebugUnitTest
   .\gradlew.bat :app:assembleDebug
   ```

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Build Guide](docs/BUILD_GUIDE.md)
- [llama.cpp Integration](docs/LLAMA_CPP_INTEGRATION.md)
- [Model Setup](docs/MODEL_SETUP.md)
- [Database Design](docs/DATABASE_DESIGN.md)
- [Hardware Acceleration](docs/HARDWARE_ACCELERATION.md)
- [GPU & NPU Offload Plan](docs/GPU_NPU_OFFLOAD_PLAN.md)
- [Testing Guide](docs/TESTING_GUIDE.md)
- [Privacy](docs/PRIVACY.md)
- [Roadmap](docs/ROADMAP.md)
