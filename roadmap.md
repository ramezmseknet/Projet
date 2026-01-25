# Project Cleanup & Refactoring Roadmap

This document outlines the plan and strategy for cleaning up the codebase, removing redundant logic, and refactoring screen management to improve maintainability.

---

## 1. Analysis Findings

The following issues were identified during the project analysis:

| Issue | Description | Impact |
|-------|-------------|--------|
| **Unused Entities** | `Wall`, `Entry`, `Coin`, `Gem`, `Key` classes exist but are not used by the game engine. | Unnecessary code bloat, confusion for developers. |
| **Redundant Logic** | `Exit` class is only a base for `ExitDoor` and has no independent use. | Unnecessary inheritance complexity. |
| **Code Duplication** | Multiple Screen classes (`MenuScreen`, `GameOverScreen`, etc.) repeat setup logic. | higher maintenance cost, risk of inconsistent behavior. |

---

## 2. Refactoring Strategy

### Phase 1: Entity Cleanup
Remove classes that are not actively participating in the `GameWorld` logic. The game currently uses `Maze` tile data and `GameWorld` logic to handle walls, entry points, and collectibles.

#### Target Classes for Deletion:
- `core/src/de/tum/cit/fop/maze/entity/Wall.java`
- `core/src/de/tum/cit/fop/maze/entity/Entry.java`
- `core/src/de/tum/cit/fop/maze/entity/collectible/Coin.java` (Logic moved to event/basic collectible)
- `core/src/de/tum/cit/fop/maze/entity/collectible/Gem.java`
- `core/src/de/tum/cit/fop/maze/entity/collectible/Key.java` (Replaced by `Lever` mechanics)

#### Inheritance Simplification:
- Merge `Exit` logic into `ExitDoor`.
- Delete `Exit.java`.

### Phase 2: Screen Architecture Refactoring
Consolidate common screen setup code into the existing `AbstractScreen` class.

#### Target Screens:
- `MenuScreen.java`
- `GameOverScreen.java`
- `FinishScreen.java`
- `LevelSelectionScreen.java` (Review)
- `PauseScreen.java` (Review)

#### Refactoring Steps:
1.  **Extend `AbstractScreen`**: Change class definition to extend `AbstractScreen`.
2.  **Remove Boilerplate**: Delete `camera`, `viewport`, and `stage` fields from subclass.
3.  **Simplify Constructor**: Use `super(game)` to initialize the stage and camera.
4.  **Simplify Methods**: Remove `resize()`, `dispose()`, and `show()` if they only contain standard `stage` calls (handled by parent).

### Phase 3: Audio System Centralization
Centralize audio resource management into `AudioManager` to remove hardcoded paths and loading logic from `MazeRunnerGame`.

#### Target Classes:
- `core/src/de/tum/cit/fop/maze/audio/AudioManager.java`
- `core/src/de/tum/cit/fop/maze/MazeRunnerGame.java`

#### Refactoring Steps:
1.  **Update `AudioManager`**: Add constants for file paths and a `loadAllAudio()` method.
2.  **Clean `MazeRunnerGame`**: Remove audio constants and `loadSoundEffects()` method. Update initialization to use `AudioManager`.

---

## 3. Implementation Checklist

### Phase 1: Entity Cleanup
- [ ] Delete `Wall.java`
- [ ] Delete `Entry.java`
- [ ] Delete `Coin.java`
- [ ] Delete `Gem.java`
- [ ] Delete `Key.java`
- [ ] Merge `Exit.java` logic into `ExitDoor.java`
- [ ] Delete `Exit.java`

### Phase 2: Screen Refactoring
- [ ] Refactor `MenuScreen` to extend `AbstractScreen`
- [ ] Refactor `GameOverScreen` to extend `AbstractScreen`
- [ ] Refactor `FinishScreen` to extend `AbstractScreen`
- [ ] Verify `LevelSelectionScreen` for duplication
- [ ] Verify `PauseScreen` for duplication

### Phase 3: Audio Centralization
- [ ] Add file path constants to `AudioManager.java`
- [ ] Implement `loadAllAudio()` in `AudioManager.java`
- [ ] Remove audio constants/methods from `MazeRunnerGame.java`
- [ ] Update `MazeRunnerGame.initializeAudio()` to use `loadAllAudio()`

### Phase 4: Verification
- [ ] **Compile**: Ensure project builds without errors.
- [ ] **Run Game**: Test main menu, gameplay start, and game over screens.
- [ ] **Visual Check**: Verify that removing unused entities (like `Wall` class) didn't break rendering (walls are rendered based on tile type, not entity class).

---

## 4. Future Considerations

- **Unified UI Styling**: Consolidate UI style definitions (fonts, colors) into a central theme manager if not already fully done.
- **Event System Expansion**: Continue moving game logic to the event bus system (as seen in `sfx_roadmap.md`).
