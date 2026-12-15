# Hardware Acceleration & Performance Diagnostics (Phases 5–6)

1. **CPU Inference (Active)**
   - Compiled for `arm64-v8a` with `GGML_CPU_KLEIDIAI=ON` and `GGML_OPENMP=ON`.
   - Default thread count is `6` (tuned for Snapdragon 8 Gen 3 prime + performance cores).

2. **Adreno 750 GPU (Evaluated)**
   - `LlamaCppInferenceEngine` probes `nativeGetActiveBackend()` for `Vulkan` or `OpenCL` backend registration.
   - GPU layer offloading controls in `SettingsScreen` are exposed only when a GPU backend is genuinely registered.

3. **Qualcomm Hexagon NPU (Phase 6 Investigation & Policy)**
   - Upstream `llama.cpp` (`ggml/src/ggml-hexagon/CMakeLists.txt`) supports Hexagon HTP offload only when compiled with the proprietary Qualcomm Hexagon SDK (`HEXAGON_SDK_ROOT` and `HEXAGON_TOOLS_ROOT`) and signed HTP skel libraries.
   - Because the Hexagon SDK is not bundled in this build, `LlamaCppInferenceEngine` retains the standard `arm64-v8a` CPU backend and never labels NPU as active.
   - `HardwareCapabilityProber` safely detects Qualcomm SoC / `/vendor/lib64/libcdsprpc.so` presence without crashing.
   - `NpuCompatibilityPolicy` enforces architecture (`llama`, `qwen2`) and quantization (`Q4_0`, `Q8_0`, `IQ4_NL`) constraints so `Q4_K_M` models cleanly fall back to CPU/GPU.
