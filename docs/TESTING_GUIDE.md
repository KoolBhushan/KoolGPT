# Testing Guide

## Automated Tests
- **Unit Tests**: `:domain:test` (use cases, configuration logic) and `:ai:api:test` (prompt formatting, chat templates).
- **Integration & UI Tests** *(Phase 3+)*: Room DAO tests, Compose UI tests for chat/models/settings.

## Physical Device Validation (Samsung Galaxy S24 Ultra)
Verify model loading, offline inference, token streaming, cancellation, model switching, native memory cleanup, CPU fallback, GPU offload detection, and low-memory handling before release.
