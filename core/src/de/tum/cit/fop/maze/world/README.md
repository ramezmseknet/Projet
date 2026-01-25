# world

## Purpose
Maze world logic, rendering, and game rules.

## Files
- `AutoTileMapper.java` — Maps wall shapes to tile textures
- `Camera2DController.java` — Tracks and zooms the camera
- `ChallengeModifier.java` — Modifiers that change difficulty
- `DifficultyManager.java` — Manages difficulty settings
- `GameMode.java` — Enum for campaign vs endless modes
- `GameStateManager.java` — Manages world state changes
- `GameWorld.java` — Main simulation loop for entities
- `Maze.java` — In-memory maze grid representation
- `MazeLoader.java` — Loads maze layouts from `.properties`
- `ProceduralMazeGenerator.java` — Procedural maze generation
- `TileType.java` — Tile definitions and properties

## Fit in the System
This is the engine of gameplay: it owns the maze and entity updates.
