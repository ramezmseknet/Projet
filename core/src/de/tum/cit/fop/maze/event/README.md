# event

## Purpose
Event system for gameplay signals.

## Files
- `CoinCollectedEvent.java` — Event when coins are collected
- `DoorUnlockedEvent.java` — Event when doors unlock
- `EnemyDamagedEvent.java` — Event when an enemy is damaged
- `EnemyDefeatedEvent.java` — Event when an enemy is defeated
- `EventBus.java` — Interface for event dispatch
- `EventListener.java` — Listener interface
- `GameEvent.java` — Base event type
- `GameOverEvent.java` — Event when game ends
- `HeartCollectedEvent.java` — Event when a heart is collected
- `KeyCollectedEvent.java` — Event when keys are collected
- `LevelCompletedEvent.java` — Event when a level is completed
- `LeverToggledEvent.java` — Event when a lever is toggled
- `PlayerDamagedEvent.java` — Event when player takes damage
- `PlayerDeathEvent.java` — Event when player dies
- `PowerUpActivatedEvent.java` — Event when power-up is activated
- `SimpleEventBus.java` — Event bus implementation

## Fit in the System
Used for decoupling gameplay logic from audio, UI, and achievements.
