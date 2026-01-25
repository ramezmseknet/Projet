# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Maze Runner is a 2D tile-based maze game built with LibGDX (v1.12.1) and Java 17. Players navigate procedurally generated or pre-designed mazes, avoid enemies, collect items, and find the exit.

## Build Commands

```bash
# Run the game (desktop)
./gradlew desktop:run

# Build distributable JAR
./gradlew desktop:dist

# Run with debug
./gradlew desktop:debug
```

Note: On macOS, the game uses `-XstartOnFirstThread` JVM argument automatically.

## Project Structure

- `core/` - Main game code (all game logic lives here)
- `desktop/` - Desktop launcher (Lwjgl3Application entry point)
- `assets/` - Game assets (textures, audio, UI skins)
- `maps/` - Level files (.properties format)
- `config/` - Runtime configuration (keybindings.json)

## Architecture

### Core Game Loop
- `MazeRunnerGame` (extends libGDX `Game`) - Central game class managing screens, shared resources (SpriteBatch, Skin), and screen transitions
- `GameScreen` - Main gameplay screen that creates and manages `GameWorld`
- `GameWorld` - Manages all game entities (Player, Enemies, Collectibles, Obstacles) and game logic during gameplay

### Screen System
All screens extend `AbstractScreen` which provides:
- Shared camera, viewport, and stage setup
- Standard screen lifecycle (show/hide/resize/dispose)
- Uses `ScreenViewport` with `OrthographicCamera`

### Entity System
- `AbstractEntity` - Base class for all game objects with position, bounds, and tile coordinates
- `Player` - Player entity with movement, lives, power-ups, and corner forgiveness system
- `Enemy` subclasses (`ChaserEnemy`, `PatrolEnemy`, `GhostEnemy`, `TeleportEnemy`, `BossEnemy`)
- `Collectible` - Items that can be picked up (Heart, PowerUp, Lever)
- `Obstacle` - Hazards (SpikeTrap, MovingObstacle)

### Event Bus
Game uses a publish-subscribe event system (`EventBus` interface, `SimpleEventBus` implementation):
- Events: `PlayerDamagedEvent`, `CoinCollectedEvent`, `DoorUnlockedEvent`, `GameOverEvent`, etc.
- Decouples game systems (audio, achievements, statistics) from core gameplay

### Input System
- `Action` enum defines all bindable actions (movement, interact, pause, etc.)
- `InputBindings` interface with `JsonInputBindings` loading from `config/keybindings.json`
- Key bindings are stored as LibGDX `Input.Keys` integer values

### Audio System
`AudioManager` (singleton) handles:
- Music tracks (menu, gameplay) with automatic switching
- Sound effects loaded by name
- Volume/mute settings persisted via LibGDX Preferences

### World/Maze
- `Maze` - Grid of `TileType` values, provides tile queries and pathfinding support
- `MazeLoader` - Loads maze from .properties files
- `ProceduralMazeGenerator` - Generates random mazes
- Tile size: 64 pixels (defined in `Constants.TILE_SIZE`)

### AI Pathfinding
- `AStarPathfinder` implements A* algorithm for enemy navigation
- Enemies use state machine (`EnemyAIState`) for behavior (Idle, Patrol, Chase)

## Key Constants (util/Constants.java)

- `TILE_SIZE = 64` pixels
- `PLAYER_WALK_SPEED = 200f` pixels/second
- `PLAYER_RUN_MULTIPLIER = 2.0f`
- `DEFAULT_PLAYER_LIVES = 3`
- Corner forgiveness settings for smooth corridor entry

## Level Format

Levels are `.properties` files in `maps/` with format:
```
x,y=tileValue
```
Tile values: 0=Floor, 1=Wall, 2=Entry, 3=Exit, 4=Enemy, 5=Trap, 6=Key, 7=Heart, etc.

## UI

Uses LibGDX Scene2D with Craftacular UI skin (`craft/craftacular-ui.json`).
