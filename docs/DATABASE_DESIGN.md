# Database & Preferences Design (Phase 3)

## Room Database (`:core:database`)
`KoolGptDatabase` (`koolgpt.db`, schema v1, `exportSchema = true`) stores:
- **`conversations`** (`ConversationEntity`): `id` (PK), `title`, `createdAt`, `updatedAt`, `isPinned`, `modelId`. Indexed on `(isPinned, updatedAt)` and `updatedAt`.
- **`messages`** (`MessageEntity`): `id` (PK), `conversationId` (FK -> `conversations.id` `ON DELETE CASCADE`), `role`, `content`, `createdAt`, `generationStatus`, `tokenCount`, `tokensPerSecond`. Indexed on `(conversationId, createdAt)`.
- **`models`** (`ModelEntity`): `id` (PK), `name`, `description`, `repository`, `filename`, `localPath`, `parameterCount`, `sizeBytes`, `requiredRamBytes`, `contextLength`, `quantization`, `architecture`, `chatTemplateType`, `isDownloaded`, `isDefault`.

Non-destructive Room migrations are enforced (no `fallbackToDestructiveMigration()`). Schema JSON files are exported to `core/database/schemas/`.

## DataStore (`:core:preferences`)
`SettingsDataStore` (`koolgpt_settings`) persists `AppSettings`: `defaultModelId`, `temperature`, `topP`, `topK`, `repeatPenalty`, `maxTokens`, `contextSize`, `threadCount`, `gpuLayers`, `selectedBackend`, `systemPrompt`, and `themeMode`.
