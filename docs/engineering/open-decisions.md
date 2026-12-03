# Open Technical Decisions

The referenced conversation preview establishes product name, local-first positioning, Android/Kotlin direction, and the feature areas. It does not settle the following implementation choices. Resolve and record them before the relevant phase.

| Decision | Status / Starting Point | Resolve by |
|---|---|---|
| Minimum and target Android SDK | **Resolved (Phase 0):** `minSdk = 26`; planned `targetSdk = 35/36` verified at release ([phase-0-foundation-design.md](phase-0-foundation-design.md)) | Phase 0 |
| MediaStore + SAF coverage policy | **Resolved (Phase 0):** Dual-source `MediaStore` + `SAF` + `TrackReconciler`; no `MANAGE_EXTERNAL_STORAGE` ([phase-0-foundation-design.md](phase-0-foundation-design.md)) | Phase 0 |
| Gradle module structure | **Resolved (Phase 0):** Single `:app` module with feature-oriented packages ([phase-0-foundation-design.md](phase-0-foundation-design.md)) | Phase 0 |
| Dependency injection | **Resolved (Phase 0):** Hilt ([phase-0-foundation-design.md](phase-0-foundation-design.md)) | Phase 0 |
| Tag reader/writer library and license | Evaluate format coverage, SAF compatibility, maintenance, license | Before metadata editing |
| Supported audio/tag formats | **Resolved (Phase 0 baseline):** Core Media3 (`MP3`, `FLAC`, `M4A/AAC`, `OGG/Opus`, `WAV`); full tag compatibility matrix in Phase 3 ([phase-0-foundation-design.md](phase-0-foundation-design.md)) | Phase 0/3 |
| Queue restore policy after force-stop/reboot | Restore last queue and position behind a preference | Phase 1 |
| Statistics completion threshold | Define with product behavior and test examples | Phase 2 |
| Voice recognition provider | Prefer on-device where available; define disclosure/fallback | Before voice feature |
| Audio effect implementation | Capability probe and device test before committing controls | Before audio effects |
| Backup encryption | Decide only with key recovery and threat model | Before backup release |
| Widgets and Android Auto scope | Prioritize after core service; decide supported surfaces | Phase 2 |
| Commercial name clearance | Check trademark, store, and domain before public release | Before launch |
