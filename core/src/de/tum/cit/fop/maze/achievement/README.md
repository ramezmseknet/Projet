# achievement

## Purpose
Achievement definitions, progress tracking, and unlock logic.

## Files
- `Achievement.java` — Data model for a single achievement
- `AchievementDefinitions.java` — Loads and exposes achievement definitions
- `AchievementManager.java` — Tracks progress and unlocks achievements
- `AchievementProgress.java` — Runtime progress state per achievement
- `AchievementType.java` — Enumeration of achievement categories
- `AchievementUnlockListener.java` — Listener interface for unlock events

## Fit in the System
Listens to game events and reports achievement progress to UI and stats.
