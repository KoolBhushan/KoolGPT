# Privacy & Security

KoolGPT is designed as a **private, offline-first** personal AI assistant:

1. **Local Inference**: All normal inference runs on-device. No prompts or responses are sent to external servers.
2. **Zero Telemetry**: No analytics, crash-reporting SDKs, or hidden network calls are included.
3. **Minimal Permissions**: No unnecessary Android permissions are requested. Backup (`allowBackup="false"`) and cloud/device-transfer extraction rules exclude local app data.
4. **Network Scope**: Network access is reserved exclusively for user-initiated GGUF model downloads (Phase 4).
