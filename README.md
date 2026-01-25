# Maze Runner

## Project Overview
Maze Runner is a desktop game built with LibGDX. The player navigates a tile-based maze, collects items, avoids enemies, and reaches the exit. The project exists to provide a complete, runnable example of a LibGDX game with screens, assets, saving, achievements, and progression.

## Target Audience
Junior developers who want to learn how a LibGDX game is structured and how its parts connect.

## High-Level Architecture
- `core/` contains all game logic and assets usage
- `desktop/` contains the desktop launcher and runtime configuration
- `assets/` stores textures, audio, fonts, and UI skin files used at runtime
- `config/` holds JSON configuration such as achievements and keybindings
- `maps/` contains level layouts in `.properties` format
- `saves/` stores saved game states
- `gradle/`, `build.gradle`, `settings.gradle` define the build system

## Key Features
- Multiple game screens: menu, gameplay, pause, statistics, and more
- Tile-based maze loading from `.properties` files
- Enemy AI with pathfinding
- Achievements, progression, and skill tree
- Audio manager with music and sound effects
- Save/load system and leaderboard storage

## detailed Game Logic & System Flow

### 1. Initialization Phase
- **Entry Point**: The application starts in `DesktopLauncher` (desktop module), which creates the window and initializes the `MazeRunnerGame` class (core module).
- **Resource Loading**: `MazeRunnerGame.create()` loads heavy assets like textures, audio, and UI skins immediately. It creates the `SpriteBatch` used for all rendering.
- **Screen Management**: The game sets the active screen to `MenuScreen`.

### 2. The Gameplay Loop (`GameScreen`)
The core gameplay happens in `GameScreen`, which runs a continuous loop (60 times per second).

#### A. Input Handling
- **Raw Input**: LibGDX captures keyboard and mouse events.
- **Mapping**: `InputBindings` converts raw keys (e.g., "W", "ArrowUp") into game actions (e.g., `Action.MOVE_UP`). This allows key remapping without changing game logic.

#### B. Update Phase (`update(delta)`)
Every frame, the game updates the state of the world before drawing it.
- **GameWorld**: This is the central container for all game objects.
    - **Player Movement**: Checks input actions. Before moving, it asks the `Maze` class: "Is the target tile walkable?"
    - **Enemy AI**:
        - **PatrolEnemy**: Moves between predefined waypoints.
        - **ChaserEnemy**: Uses `AStarPathfinder` to calculate the shortest path to the player through the grid.
    - **Collision Detection**: Simple bounding box (AABB) checks determine if the player touches an enemy, item, or trap.
    - **State Checks**: Checks if the player is dead (lives <= 0) or has reached the exit.

#### C. Event System (`EventBus`)
To keep code clean, systems don't call each other directly. They use events.
- **Trigger**: When the player collects a key, `GameWorld` fires a `KeyCollectedEvent`.
- **Listeners**:
    - `AudioManager` hears this and plays "key_pickup.mp3".
    - `AchievementManager` hears this and increments the "Keys Collected" counter.
    - `HUD` hears this and updates the key count on screen.

#### D. Render Phase (`render()`)
After updating, the game draws the frame.
1. **Clear Screen**: Wipes the previous frame.
2. **Camera**: Centers the view on the player.
3. **World Rendering**: Draws the floor, walls, items, enemies, and player in that order.
4. **Lighting/Effects**: Draws particle effects or darkness overlays.
5. **UI Overlay**: Draws the HUD (health, score, minimap) on top of everything using a separate static camera.

### 3. Sub-Systems
- **Maze Generation**: `MazeLoader` reads `.properties` files. It parses coordinate keys (e.g., "0,1=1") to build a 2D array of `TileType` enums.
- **Persistence**: `JsonSaveSystem` serializes the `GameState` object (player position, inventory, level) into a JSON file in the `saves/` folder.
- **Progression**: Tracks XP gained from killing enemies or finishing levels. Unlocked skills (like extra speed) modify player attributes during the initialization of `GameScreen`.

## How to Run
- Windows: `gradlew.bat desktop:run`
- macOS/Linux: `./gradlew desktop:run`

## How to Build a Runnable JAR
- `./gradlew desktop:dist`

## How to Test
- This repository does not include test source sets or custom test tasks beyond Gradle defaults

## How to Extend
- **Add a new level**: Create a `.properties` file in `maps/` and reference it from the menu or level selection.
- **Add a new entity**: Create a class under `core/src/.../entity` and register it in `GameWorld`.
- **Add new tiles**: Update `TileType` and adjust `MazeLoader` or rendering logic as needed.
- **Add UI**: Implement a new Screen in `core/src/.../maze` and wire it in `MazeRunnerGame`.

## Root Files
- `.gitattributes` — Git behavior rules for line endings and diffs
- `.gitignore` — Git ignore rules
- `CLAUDE.md` — Project guidance for assistant tooling
- `build.gradle` — Root Gradle build config and dependency versions
- `gradle.properties` — Gradle build properties
- `gradlew` — Gradle wrapper script for macOS/Linux
- `gradlew.bat` — Gradle wrapper script for Windows
- `leaderboard.json` — Stored leaderboard entries
- `roadmap.md` — Project roadmap notes
- `settings.gradle` — Gradle module list
- `statistics.json` — Stored play-time statistics
