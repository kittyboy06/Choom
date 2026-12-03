# Platform Limitations and Risks

| Risk | Impact | Mitigation |
|---|---|---|
| Android storage permission model varies by OS/target SDK | Partial or confusing library access | Version-aware permission mapping, SAF fallback, clear source scope |
| SAF provider behavior differs | Scans/writes may fail or lack atomic replace | Capability checks, per-provider errors, safe export fallback |
| USB devices may not expose usable document trees | User expects universal USB browsing | Detect available providers; document device limitation; avoid false promises |
| Codec support differs by device | Some files cannot play | Media3 capability/error reporting and representative device tests |
| Background execution restrictions | Playback/service interruption | Correct MediaSessionService/foreground behavior and lifecycle testing |
| Audio effects differ by route/vendor | Controls inconsistent or unavailable | Capability-gated UI and explicit output status |
| Metadata formats and tag libraries vary | Corruption or lost fields | Transactional write, format-specific tests, verify and recovery |
| Large libraries stress scan/UI/database | Slow startup or memory pressure | Paging, incremental scans, bounded concurrency, profiling |
| Name may have existing commercial use | Branding/legal conflict | Check app-store, domain, and trademark availability before release |

Platform behavior should be confirmed against the selected target SDK and current Android documentation during implementation.
