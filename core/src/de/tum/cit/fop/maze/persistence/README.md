# persistence

## Purpose
Persistence utilities for game state and statistics.

## Files
- `GameState.java` — Serializable data model for saved state
- `JsonSaveSystem.java` — JSON-based save/load implementation
- `SaveSystem.java` — Interface for saving and loading
- `StatisticsTracker.java` — Tracks session statistics and writes totals

## Fit in the System
Used by `MazeRunnerGame` and screens to store progress data.
