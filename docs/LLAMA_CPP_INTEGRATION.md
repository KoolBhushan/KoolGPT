# llama.cpp Integration (Phase 2)

## Pinned Version
- **Repository**: `https://github.com/ggml-org/llama.cpp`
- **Pinned Commit**: `4530d1c` (`third_party/llama.cpp`)
- **Primary Reference**: `third_party/llama.cpp/examples/llama.android`

### Upgrading `llama.cpp`
1. Fetch and checkout the target release tag or commit in `third_party/llama.cpp`:
   ```powershell
   git -C third_party/llama.cpp fetch --depth 1 origin <commit-or-tag>
   git -C third_party/llama.cpp checkout FETCH_HEAD
   ```
2. Diff `examples/llama.android/lib/src/main/cpp/ai_chat.cpp` and `CMakeLists.txt` for any API or CMake flag changes.
3. Update `ai/llamacpp/src/main/cpp/koolgpt_llama.cpp` and rebuild `:ai:llamacpp` + `:app:assembleDebug`.

## Architecture
- `:ai:llamacpp` compiles `koolgpt-llama` (`CMakeLists.txt` + `koolgpt_llama.cpp`) against `llama` and `llama-common`.
- `LlamaCppNativeBridge` exposes JNI calls; `LlamaCppInferenceEngine` implements `:domain`'s `InferenceEngine` with `Mutex` synchronization, `GgufValidator` pre-flight checks, token streaming, and explicit `nativeUnload()` cleanup.
- Targets `arm64-v8a` (with `GGML_CPU_KLEIDIAI=ON` and `GGML_OPENMP=ON`) and `x86_64`.
