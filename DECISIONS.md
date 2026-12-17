# Decisions

- **Package name:** `com.enzatech.habitos` (lowercase source folders). PLAN.md suggested `com.enzatech.HabitOS`; Android convention is a lowercase package, matching the folder tree in the Phase 0 prompt.
- **Kotlin:** 2.3.21. Latest 2.3.x stable. AGP 8.13.2 documents Kotlin 2.3 support; Kotlin 2.4+ is outside that stated AGP 8.13.2 Kotlin 2.3 line.
- **KSP:** 2.3.16 (latest stable). KSP 2.3.x is decoupled from the Kotlin compiler version and requires Gradle 8.13+ and KGP 2.2.10+.
- **Compose BOM:** 2026.12.00 (latest stable on developer.android.com).
- **kotlinx-serialization-json:** 1.11.0, not 1.13.0. 1.13.0 is built on Kotlin 2.4.10; using it with Kotlin 2.3.21 risks metadata incompatibility.
- **Later-phase folders:** empty directories are kept with `.gitkeep` so Git tracks the tree. No Phase 1+ implementation until requested.
