# KoolGPT GPU & NPU Offload Plan

This document outlines how to enable **Adreno 750 GPU** and **Qualcomm Hexagon NPU** inference offload in KoolGPT on the **Samsung Galaxy S24 Ultra (Snapdragon 8 Gen 3)** while keeping the `arm64-v8a` CPU backend as a reliable fallback.

---

## Current Baseline in Repository

- **Pinned `llama.cpp`**: `third_party/llama.cpp` at commit `4530d1c`.
- **Active Native Build** (`ai/llamacpp/build.gradle.kts` & `ai/llamacpp/src/main/cpp/CMakeLists.txt`):
  - Targets `arm64-v8a` (`GGML_CPU_KLEIDIAI=ON`, `GGML_OPENMP=ON`) and `x86_64`.
  - Uses `GGML_BACKEND_DL=ON` with `useLegacyPackaging = true` in `app/build.gradle.kts` so `libggml-*.so` backends are extracted to `nativeLibraryDir` and loaded via `ggml_backend_load_all_from_path()`.
- **Runtime Probing & Policy**:
  - `LlamaCppInferenceEngine` queries `nativeGetActiveBackend()` (`ggml_backend_reg_get`) to detect `Vulkan` / `OpenCL` / `HTP` / `Hexagon` / `QNN`.
  - `HardwareCapabilityProber` checks SoC and `/vendor/lib64/libcdsprpc.so`.
  - `NpuCompatibilityPolicy` gates NPU eligibility by architecture (`llama`, `qwen2`) and quantization (`Q4_0`, `Q8_0`, `IQ4_NL`).

---

## Track 1: Adreno 750 GPU Offload (Vulkan / OpenCL)

### Option A — Vulkan Backend (`GGML_VULKAN=ON`) *(Recommended First)*
Android 10+ (API 29+) ships Vulkan loader support (`libvulkan.so`) in the Android NDK, and Snapdragon 8 Gen 3 / Adreno 750 has full Vulkan 1.3 driver support without requiring vendor-proprietary SDK headers.

#### Prerequisites
1. Install the **Vulkan SDK** (specifically `glslc` shader compiler) on the build machine and ensure `glslc` is on `PATH` (or pass `-DVulkan_GLSLC_EXECUTABLE=...`).
2. Verify `third_party/llama.cpp/ggml/src/ggml-vulkan/CMakeLists.txt` cross-compiles cleanly with Android NDK `27.0.12077973`.

#### Implementation Steps
1. **CMake / Gradle Flags** (`ai/llamacpp/build.gradle.kts`):
   - Add `-DGGML_VULKAN=ON` to `externalNativeBuild.cmake.arguments` (for `arm64-v8a`).
   - Confirm `libggml-vulkan.so` is packaged in `app-debug.apk` / `app-release.apk`.
2. **Engine Wiring** (`ai/llamacpp/src/main/kotlin/com/koolgpt/ai/llamacpp/LlamaCppInferenceEngine.kt`):
   - `LlamaCppInferenceEngine` already checks `registeredBackends.contains("Vulkan", ignoreCase = true)` and passes `configuration.gpuLayers` to `nativeLoadModel(...)`.
   - Update `GenerationMetrics.backendUsed` to report `InferenceBackend.VULKAN` when `gpuAvailable && configuration.gpuLayers > 0`.
3. **Safe Layer & Context Limits**:
   - Start with partial layer offloading (e.g., `gpuLayers = 12..24` for 1.5B/3B Q4_K_M) and benchmark memory + thermal behavior on the S24 Ultra.
   - If `llama_model_load_from_file` or `llama_init_from_model` fails with `gpuLayers > 0`, automatically retry once with `gpuLayers = 0` (CPU fallback) and notify the user.
4. **Device Verification**:
   - Confirm `Settings & Diagnostics` shows `GPU Offload: Available` and `Active Backend` includes `Vulkan`.
   - Benchmark `Qwen2.5 1.5B Q4_K_M` and `Qwen2.5 3B Q4_K_M` (prompt processing `pp` and token generation `tg`, TTFT, and RAM).

### Option B — OpenCL Backend (`GGML_OPENCL=ON`) *(Alternative)*
- Requires OpenCL headers/ICD loader (`libOpenCL.so` stub or Khronos OpenCL-Headers + ICD) and `third_party/llama.cpp/ggml/src/ggml-opencl`.
- Note: On Android, `/vendor/lib64/libOpenCL.so` may be restricted by the linker namespace unless loaded via `dlopen` or `GGML_OPENCL_EMBED_KERNELS=ON`. Evaluate only if Vulkan shows bottlenecks on Adreno 750.

---

## Track 2: Qualcomm Hexagon NPU Offload (`ggml-hexagon` / QNN)

Inspecting `third_party/llama.cpp/ggml/src/ggml-hexagon/CMakeLists.txt` shows that non-stub Hexagon HTP offload requires Qualcomm's proprietary toolchain.

### Prerequisites
1. Download and install:
   - **Qualcomm Hexagon SDK** (`HEXAGON_SDK_ROOT`)
   - **Qualcomm Hexagon Tools / Clang** (`HEXAGON_TOOLS_ROOT`)
2. Obtain/configure HTP skel signing (`HEXAGON_HTP_CERT`) for the target Hexagon architecture (Snapdragon 8 Gen 3 uses **Hexagon v75**).
3. Ensure `Python3` is available on `PATH` for IDL generation (`build_idl(htp/htp_iface.idl htp_iface)`).

### Implementation Steps
1. **CMake / Gradle Integration**:
   - Pass `-DGGML_HEXAGON=ON`, `-DHEXAGON_SDK_ROOT=<path>`, and `-DHEXAGON_TOOLS_ROOT=<path>` in `ai/llamacpp/build.gradle.kts` (only for `arm64-v8a`, never `x86_64`).
   - Package the generated `libggml-hexagon.so` and `libggml-htp-v75.so` skel libraries into `jniLibs`.
2. **Model & Quantization Gating**:
   - Add `Q4_0` GGUF variants to `DefaultModelCatalogue` (e.g., `Qwen2.5 1.5B Q4_0` / `Llama 3.2 1B Q4_0`).
   - Enforce `NpuCompatibilityPolicy.check(model)` before enabling NPU offload; automatically fall back to CPU/Vulkan for `Q4_K_M` or unsupported architectures.
3. **Runtime Selection & Fallback**:
   - Add an explicit **NPU Offload** toggle in `SettingsScreen` (visible only when `diag.npuBackendActive || (diag.npuHardwareDetected && hexagonBackendBundled)`).
   - Wrap NPU initialization/inference with automatic CPU fallback if FastRPC (`/vendor/lib64/libcdsprpc.so`) or HTP initialization fails.
4. **Device Verification on S24 Ultra**:
   - Verify `ggml_backend_load_all_from_path()` loads `libggml-hexagon.so` without SELinux/linker namespace errors.
   - Compare TTFT, `tok/s`, power/thermal throttling, and output correctness against CPU and Vulkan baselines.

---

## Rollout Checklist

- [ ] Install Vulkan SDK (`glslc`) and test `-DGGML_VULKAN=ON` build for `arm64-v8a`.
- [ ] Add automatic `gpuLayers = 0` fallback on GPU OOM/load failure.
- [ ] Benchmark CPU vs. Vulkan on S24 Ultra (`Qwen2.5 0.5B`, `1.5B`, `3B`).
- [ ] Install Qualcomm Hexagon SDK + Tools and test `-DGGML_HEXAGON=ON` build.
- [ ] Add `Q4_0` GGUF catalogue entries and verify `NpuCompatibilityPolicy` routing on S24 Ultra.
