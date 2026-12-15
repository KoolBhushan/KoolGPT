# KoolGPT Architecture

KoolGPT follows **Clean Architecture + MVVM** enforced via Gradle module boundaries.

## Module Dependency Graph

- `:core:common` — Pure Kotlin dispatchers and domain error types (`AppError`).
- `:domain` — Pure Kotlin/JVM module with zero Android or llama.cpp dependencies. Contains entities (`ChatMessage`, `Conversation`, `AiModel`, `AppSettings`), repository interfaces, `InferenceEngine`, `PromptFormatter`, and use cases (`SendMessageUseCase`, `LoadModelUseCase`, etc.).
- `:ai:api` — Prompt formatting (`ChatTemplateManager`, `DefaultPromptFormatter`) and Phase 1 `MockInferenceEngine`.
- `:data` — Implements `:domain` repositories (`ConversationRepository`, `ModelRepository`, `SettingsRepository`) and provides Hilt bindings (`DataModule`).
- `:core:ui` — Material 3 theme (`KoolGptTheme`), typography, and `MarkdownText` component.
- `:app` — Presentation layer (`ChatScreen`, `ConversationsScreen`, `ModelsScreen`, `SettingsScreen`), ViewModels, Navigation Compose, and `KoolGptApplication`.

## Phase Roadmap Alignment

- **Phase 1 (Current)**: Clean Architecture foundation, Material 3 UI, Hilt DI, Navigation, Chat/Conversations/Models/Settings screens, `DefaultPromptFormatter`, and `MockInferenceEngine`.
- **Phase 2**: Add `:ai:llamacpp` (NDK + CMake + JNI) implementing `InferenceEngine` using upstream `llama.cpp`.
- **Phase 3**: Add `:core:database` (Room) and `:core:preferences` (DataStore) to replace in-memory repositories.
- **Phase 4+**: Real GGUF model downloader, storage management, Adreno GPU (OpenCL/Vulkan) evaluation, and optional Qualcomm NPU investigation.
