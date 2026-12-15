# Model Setup & Management (Phase 4)

Models are stored in app-private storage under `files/models/` (never bundled inside the APK).

## Download & Integrity Flow
1. `RoomModelRepository` seeds the catalogue from `DefaultModelCatalogue` into Room (`models` table) and reconciles `localPath` against `files/models/`.
2. `GgufModelDownloader` downloads directly from Hugging Face (`https://huggingface.co/<repository>/resolve/main/<filename>?download=true`) into `<filename>.part`:
   - Checks available disk space via `StatFs` before starting.
   - Supports pause/resume via HTTP `Range: bytes=<offset>-` (`206 Partial Content`).
   - Validates the `"GGUF"` magic header before moving `.part` to `.gguf`.
3. Deleting a model unloads it first if currently active in `LlamaCppInferenceEngine`, then removes `.gguf` and `.part` files.

## Initial Candidate Models

| Model | Quantization | Purpose |
| :--- | :--- | :--- |
| Qwen2.5 0.5B Instruct | GGUF Q4_K_M | Lightweight baseline |
| Qwen2.5 1.5B Instruct | GGUF Q4_K_M | Main initial default candidate |
| Qwen2.5 3B Instruct | GGUF Q4_K_M | Higher-quality experiment |
| Llama 3.2 1B Instruct | GGUF Q4_K_M | Lightweight alternative |
| Llama 3.2 3B Instruct | GGUF Q4_K_M | Quality comparison |
