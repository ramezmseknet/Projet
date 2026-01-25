package de.tum.cit.fop.maze.world;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import de.tum.cit.fop.maze.entity.Direction;
import de.tum.cit.fop.maze.entity.ExitDoor;
import de.tum.cit.fop.maze.entity.GameObject;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.entity.collectible.Collectible;
import de.tum.cit.fop.maze.entity.enemy.Enemy;
import de.tum.cit.fop.maze.entity.interactable.Lever;
import de.tum.cit.fop.maze.entity.obstacle.Obstacle;
import de.tum.cit.fop.maze.entity.collectible.Heart;
import de.tum.cit.fop.maze.event.EventBus;

import de.tum.cit.fop.maze.event.EnemyDamagedEvent;
import de.tum.cit.fop.maze.event.EnemyDefeatedEvent;
import de.tum.cit.fop.maze.event.GameOverEvent;
import de.tum.cit.fop.maze.event.LeverToggledEvent;
import de.tum.cit.fop.maze.event.PlayerDamagedEvent;
import de.tum.cit.fop.maze.event.DoorUnlockedEvent;
import de.tum.cit.fop.maze.input.Action;
import de.tum.cit.fop.maze.input.InputBindings;
import de.tum.cit.fop.maze.util.Constants;

import java.util.ArrayList;

import java.util.LinkedList;
import java.util.List;

import java.util.Random;
import de.tum.cit.fop.maze.entity.collectible.Coin;

/**
 * Manages all game entities and world logic.
 * Central hub for game state during gameplay.
 */
public class GameWorld {

    private final Maze maze;
    private final Player player;
    private final List<Enemy> enemies;
    private final List<Collectible> collectibles;
    private final List<Obstacle> obstacles;
    private final List<GameObject> allEntities;
    private final List<ExitDoor> exitDoors;
    private final List<Lever> levers;

    private final InputBindings inputBindings;
    private final EventBus eventBus;

    // Textures for rendering
    private TextureRegion floorTexture;
    private TextureRegion entryTexture;
    private TextureRegion exitTexture;
    private TextureRegion trapTexture;

    // Autotiling for walls
    private AutoTileMapper autoTileMapper;

    // Direction key priority stack (most recent at end)
    private final LinkedList<Direction> directionKeyStack;

    // Game state
    private boolean paused;
    private boolean gameOver;
    private boolean levelComplete;
    private float elapsedTime;
    private boolean doorWasUnlocked; // Track for DoorUnlockedEvent

    // Combat tracking
    private int totalEnemiesKilled;
    private boolean attackHitThisFrame; // Prevent hitting multiple enemies per attack frame


    /**
     * Creates a new game world.
     *
     * @param maze          The maze to use
     * @param inputBindings Input binding configuration
     * @param eventBus      Event bus for game events
     */
    public GameWorld(Maze maze, InputBindings inputBindings, EventBus eventBus) {
        this.maze = maze;
        this.inputBindings = inputBindings;
        this.eventBus = eventBus;

        this.enemies = new ArrayList<>();
        this.collectibles = new ArrayList<>();
        this.obstacles = new ArrayList<>();
        this.allEntities = new ArrayList<>();
        this.exitDoors = new ArrayList<>();
        this.levers = new ArrayList<>();

        // Create player at entry point
        Vector2 entry = maze.getEntryPoint();
        this.player = new Player((int) entry.x, (int) entry.y);
        this.player.setKeysRequired(maze.getTotalKeys());

        this.directionKeyStack = new LinkedList<>();
        this.paused = false;
        this.gameOver = false;
        this.levelComplete = false;
        this.elapsedTime = 0f;
        this.totalEnemiesKilled = 0;
        this.attackHitThisFrame = false;

        // Track player in entity list
        allEntities.add(player);

        // Create exit doors at exit positions
        createExitDoors();
    }

    /**
     * Creates ExitDoor entities at all exit positions in the maze.
     */
    private void createExitDoors() {
        for (Vector2 exitPos : maze.getExitPoints()) {
            ExitDoor door = new ExitDoor((int) exitPos.x, (int) exitPos.y);
            exitDoors.add(door);
            allEntities.add(door);
        }
    }

    /**
     * Updates all game logic.
     *
     * @param deltaTime Frame delta time
     */
    public void update(float deltaTime) {
        if (paused || gameOver || levelComplete)
            return;

        elapsedTime += deltaTime;

        // Handle player input
        handleInput(deltaTime);

        // Update player smooth movement
        boolean doorUnlocked = isAnyLeverOpen();
        player.updateMovement(deltaTime, maze, doorUnlocked);

        // Update all entities
        player.update(deltaTime);

        // Update exit doors based on key collection
        updateExitDoors();

        for (Enemy enemy : enemies) {
            enemy.update(deltaTime);
        }

        for (Collectible collectible : collectibles) {
            collectible.update(deltaTime);
        }

        for (Obstacle obstacle : obstacles) {
            obstacle.update(deltaTime);
        }

        // Check collisions
        checkCollisions();

        // Check win/lose conditions
        checkGameState();

        // Remove inactive entities
        cleanupEntities();
    }

    /**
     * Handles player input.
     * Uses a "last key wins" system: the most recently pressed direction key takes
     * priority.
     * When that key is released, movement resumes with the previous held key.
     */
    private void handleInput(float deltaTime) {
        // Check run state
        boolean running = inputBindings.isPressed(Action.RUN);
        player.setRunning(running);

        // Update direction key stack based on current key states
        updateDirectionKeyStack();

        // Get the most recent direction that's still being held
        Direction moveDir = getActiveDirection();

        // Update player's movement direction (smooth movement handles the actual
        // movement)
        player.setCurrentMoveDirection(moveDir);
        if (moveDir != Direction.NONE) {
            player.tryMove(moveDir, maze, isAnyLeverOpen());
        }

        // Handle INTERACT action (F key) - try to toggle nearby levers
        if (inputBindings.isJustPressed(Action.INTERACT)) {
            tryInteractWithNearbyLevers();
        }

        // Handle ATTACK action (Space key by default)
        if (inputBindings.isJustPressed(Action.ATTACK)) {
            player.attack();
            attackHitThisFrame = false; // Reset for new attack
        }
    }

    /**
     * Updates the direction key stack based on current key states.
     * Adds newly pressed keys to the end (highest priority).
     * Removes keys that are no longer pressed.
     */
    private void updateDirectionKeyStack() {
        // Add newly pressed direction keys to the stack (they become highest priority)
        if (inputBindings.isJustPressed(Action.MOVE_UP)) {
            directionKeyStack.remove(Direction.UP);
            directionKeyStack.addLast(Direction.UP);
        }
        if (inputBindings.isJustPressed(Action.MOVE_DOWN)) {
            directionKeyStack.remove(Direction.DOWN);
            directionKeyStack.addLast(Direction.DOWN);
        }
        if (inputBindings.isJustPressed(Action.MOVE_LEFT)) {
            directionKeyStack.remove(Direction.LEFT);
            directionKeyStack.addLast(Direction.LEFT);
        }
        if (inputBindings.isJustPressed(Action.MOVE_RIGHT)) {
            directionKeyStack.remove(Direction.RIGHT);
            directionKeyStack.addLast(Direction.RIGHT);
        }

        // Remove directions for keys that are no longer pressed
        if (!inputBindings.isPressed(Action.MOVE_UP)) {
            directionKeyStack.remove(Direction.UP);
        }
        if (!inputBindings.isPressed(Action.MOVE_DOWN)) {
            directionKeyStack.remove(Direction.DOWN);
        }
        if (!inputBindings.isPressed(Action.MOVE_LEFT)) {
            directionKeyStack.remove(Direction.LEFT);
        }
        if (!inputBindings.isPressed(Action.MOVE_RIGHT)) {
            directionKeyStack.remove(Direction.RIGHT);
        }
    }

    /**
     * Gets the active movement direction (most recently pressed key that's still
     * held).
     *
     * @return The direction to move, or NONE if no direction keys are held
     */
    private Direction getActiveDirection() {
        if (directionKeyStack.isEmpty()) {
            return Direction.NONE;
        }
        // Return the most recently pressed direction (last in the stack)
        return directionKeyStack.getLast();
    }

    /**
     * Tries to toggle any levers that the player is near.
     * Levers toggle between open and closed states when the player presses F.
     * Unlike keys, levers are NOT collected - they remain in place.
     */
    private void tryInteractWithNearbyLevers() {
        for (Lever lever : levers) {
            if (lever.isActive() && lever.isPlayerNearby(player)) {
                lever.toggle();
                eventBus.publish(new LeverToggledEvent(lever, lever.isOpen()));
                break; // Only toggle one lever per interaction
            }
        }
    }

    /**
     * Checks collisions between player and other entities.
     */
    private void checkCollisions() {
        // Player vs Collectibles (simple collection on contact)
        for (Collectible collectible : collectibles) {
            if (collectible.isActive() && !collectible.isCollected()) {
                boolean onSameTile = player.getTileX() == collectible.getTileX() &&
                        player.getTileY() == collectible.getTileY();

                if (onSameTile) {
                    collectible.onCollect(player);
                }
            }
        }

        // Player vs Obstacles (tile-based)
        TileType currentTile = maze.getTileAt(player.getTileX(), player.getTileY());
        if (currentTile == TileType.TRAP) {
            if (!player.isInvincible()) {
                boolean damageTaken = player.takeDamage(1);
                if (damageTaken) {
                    eventBus.publish(new PlayerDamagedEvent(player, 1, "trap"));
                }
            }
        }

        // Player vs Obstacles (entity-based)
        for (Obstacle obstacle : obstacles) {
            if (obstacle.isActive() && obstacle.canDamage()) {
                if (player.getTileX() == obstacle.getTileX() &&
                        player.getTileY() == obstacle.getTileY()) {
                    obstacle.onContact(player);
                }
            }
        }

        // Player attack vs Enemies
        checkPlayerAttackCollisions();

        // Player vs Enemies (contact damage)
        for (Enemy enemy : enemies) {
            if (enemy.isActive()) {
                if (player.getTileX() == enemy.getTileX() &&
                        player.getTileY() == enemy.getTileY()) {
                    if (!player.isInvincible()) {
                        boolean damageTaken = player.takeDamage(enemy.getDamage()); // Check if damage taken

                        // Only publish event if damage was actually taken
                        if (damageTaken) {
                            eventBus.publish(
                                    new PlayerDamagedEvent(player, enemy.getDamage(), enemy.getClass().getSimpleName()));
                        }
                    }
                }
            }
        }
    }

    /**
     * Checks if player's attack hits any enemies.
     * Attack reaches the tile the player is facing.
     */
    private void checkPlayerAttackCollisions() {
        if (!player.isAttacking()) {
            attackHitThisFrame = false;
            return;
        }

        // Get attack target tile based on facing direction
        Direction facing = player.getFacingDirection();
        int attackTileX = player.getTileX() + facing.dx;
        int attackTileY = player.getTileY() + facing.dy;

        // Also check the player's current tile for melee range
        for (Enemy enemy : enemies) {
            if (!enemy.isActive()) continue;

            // Check if enemy is on the attack tile or player's tile
            boolean inRange = (enemy.getTileX() == attackTileX && enemy.getTileY() == attackTileY) ||
                    (enemy.getTileX() == player.getTileX() && enemy.getTileY() == player.getTileY());

            if (inRange && !attackHitThisFrame) {
                // Try to damage the enemy (returns false if invincible)
                boolean damageDealt = enemy.takeDamage(1);

                if (damageDealt) {
                    eventBus.publish(new EnemyDamagedEvent(enemy, 1));

                    // Check if enemy died
                    if (enemy.isDead()) {
                        totalEnemiesKilled++;
                        eventBus.publish(new EnemyDefeatedEvent(enemy));
                    }

                    // Only hit one enemy per attack
                    attackHitThisFrame = true;
                }
            }
        }
    }

    /**
     * Spawns a heart collectible at the specified world position with spawn animation.
     * @param worldX World X position (pixels)
     * @param worldY World Y position (pixels)
     */
    public void spawnHeartDrop(float worldX, float worldY) {
        Heart heart = Heart.createEnemyDrop(worldX, worldY);
        addCollectible(heart);
    }

    /**
     * Updates exit door states based on lever state.
     * The door is unlocked when any lever is in the open position.
     */
    private void updateExitDoors() {
        boolean doorUnlocked = isAnyLeverOpen();
        for (ExitDoor door : exitDoors) {
            door.setUnlocked(doorUnlocked);
        }
        // Publish event when door becomes unlocked
        if (doorUnlocked && !doorWasUnlocked && !exitDoors.isEmpty()) {
            eventBus.publish(new DoorUnlockedEvent(exitDoors.get(0)));
        }
        doorWasUnlocked = doorUnlocked;
    }

    /**
     * Checks if any lever in the world is in the open state.
     *
     * @return true if at least one lever is open
     */
    public boolean isAnyLeverOpen() {
        for (Lever lever : levers) {
            if (lever.isActive() && lever.isOpen()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks win/lose conditions.
     */
    private void checkGameState() {
        // Check death
        if (player.isDead()) {
            gameOver = true;
            eventBus.publish(new GameOverEvent("death", elapsedTime, 0));
            return;
        }

        // Check exit - player can exit when lever is open
        TileType currentTile = maze.getTileAt(player.getTileX(), player.getTileY());
        if (currentTile == TileType.EXIT) {
            if (isAnyLeverOpen()) {
                levelComplete = true;
            }
            // Exit acts like wall if lever is not open
        }
    }

    /**
     * Removes inactive entities from lists.
     */
    private void cleanupEntities() {
        collectibles.removeIf(c -> !c.isActive());
        obstacles.removeIf(o -> !o.isActive());
        enemies.removeIf(e -> !e.isActive());
        allEntities.removeIf(e -> !e.isActive());
    }

    /**
     * Renders the game world.
     *
     * @param batch SpriteBatch to draw with
     */
    public void render(SpriteBatch batch) {
        // Render maze tiles
        renderMaze(batch);

        // Render exit doors
        for (ExitDoor door : exitDoors) {
            door.render(batch);
        }

        // Render levers
        for (Lever lever : levers) {
            lever.render(batch);
        }

        // Render collectibles
        for (Collectible collectible : collectibles) {
            collectible.render(batch);
        }

        // Render obstacles
        for (Obstacle obstacle : obstacles) {
            obstacle.render(batch);
        }

        // Render enemies
        for (Enemy enemy : enemies) {
            enemy.render(batch);
        }

        // Render player (on top)
        player.render(batch);
    }

    /**
     * Renders the maze tiles.
     * Note: EXIT tiles are skipped as the door entity renders there instead.
     */
    private void renderMaze(SpriteBatch batch) {
        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                TileType tile = maze.getTileAt(x, y);

                // Skip rendering tile under exit doors - the ExitDoor entity renders there
                if (tile == TileType.EXIT) {
                    continue;
                }

                TextureRegion texture = getTextureForTile(tile, x, y);

                if (texture != null) {
                    batch.draw(texture,
                            x * Constants.TILE_SIZE,
                            y * Constants.TILE_SIZE,
                            Constants.TILE_SIZE,
                            Constants.TILE_SIZE);
                }
            }
        }
    }

    /**
     * Gets the texture for a tile type at the given position.
     * - Border walls use corner/edge tiles from tiles.json
     * - Interior walls use col:3, row:0 tile
     * - Floor uses col:1, row:1 tile
     */
    private TextureRegion getTextureForTile(TileType tile, int x, int y) {
        switch (tile) {
            case WALL:
                return getWallTexture(x, y);
            case ENTRY:
                return entryTexture != null ? entryTexture : floorTexture;
            case EXIT:
                return exitTexture != null ? exitTexture : floorTexture;
            case TRAP:
                return trapTexture != null ? trapTexture : floorTexture;
            default:
                return floorTexture; // Floor and other walkable tiles
        }
    }

    /**
     * Gets the appropriate wall texture based on position.
     * Border walls (outer perimeter) use corner/edge autotiling.
     * Interior walls use the interior wall tile.
     */
    private TextureRegion getWallTexture(int x, int y) {
        if (autoTileMapper == null) {
            return null;
        }

        int mapWidth = maze.getWidth();
        int mapHeight = maze.getHeight();

        // Check if this wall is on the map border
        if (autoTileMapper.isBorderPosition(x, y, mapWidth, mapHeight)) {
            return autoTileMapper.getBorderWallTile(x, y, mapWidth, mapHeight);
        }

        // Interior wall - use the interior wall tile
        return autoTileMapper.getInteriorWallTile();
    }

    /**
     * Spawns coins randomly on walkable tiles in the maze.
     * @param numCoins Number of coins to spawn
     */
    public void spawnRandomCoins(int numCoins) {
        Random random = new Random();
        int spawned = 0;
        int maxAttempts = numCoins * 20; // Prevent infinite loop
        int attempts = 0;

        while (spawned < numCoins && attempts < maxAttempts) {
            // Generate random tile position
            int randomX = random.nextInt(maze.getWidth());
            int randomY = random.nextInt(maze.getHeight());

            // Check if position is valid for spawning
            if (isValidCoinSpawnPosition(randomX, randomY)) {
                Coin coin = new Coin(randomX, randomY, true); // With spawn animation
                addCollectible(coin);
                spawned++;
            }
            attempts++;
        }
    }

    /**
     * Checks if a tile position is valid for spawning a coin.
     * @param tileX Tile X coordinate
     * @param tileY Tile Y coordinate
     * @return true if valid spawn location
     */
    private boolean isValidCoinSpawnPosition(int tileX, int tileY) {
        TileType tile = maze.getTileAt(tileX, tileY);

        // Don't spawn on walls, entry, exit, or traps
        if (tile == TileType.WALL || tile == TileType.ENTRY ||
                tile == TileType.EXIT || tile == TileType.TRAP) {
            return false;
        }

        // Don't spawn on player's position
        if (tileX == player.getTileX() && tileY == player.getTileY()) {
            return false;
        }

        // Don't spawn where enemies are
        for (Enemy enemy : enemies) {
            if (enemy.getTileX() == tileX && enemy.getTileY() == tileY) {
                return false;
            }
        }

        // Don't spawn where other collectibles already exist
        for (Collectible c : collectibles) {
            if (c.getTileX() == tileX && c.getTileY() == tileY) {
                return false;
            }
        }

        // Don't spawn on levers
        for (Lever lever : levers) {
            if (lever.getTileX() == tileX && lever.getTileY() == tileY) {
                return false;
            }
        }

        return true; // Valid spawn location
    }

    /**
     * Adds an enemy to the world.
     *
     * @param enemy The enemy to add
     */
    public void addEnemy(Enemy enemy) {
        enemies.add(enemy);
        allEntities.add(enemy);
    }

    /**
     * Adds a collectible to the world.
     *
     * @param collectible The collectible to add
     */
    public void addCollectible(Collectible collectible) {
        collectibles.add(collectible);
        allEntities.add(collectible);
    }

    /**
     * Adds an obstacle to the world.
     *
     * @param obstacle The obstacle to add
     */
    public void addObstacle(Obstacle obstacle) {
        obstacles.add(obstacle);
        allEntities.add(obstacle);
    }

    /**
     * Adds a lever to the world.
     *
     * @param lever The lever to add
     */
    public void addLever(Lever lever) {
        levers.add(lever);
        allEntities.add(lever);
    }

    // Texture setters
    public void setFloorTexture(TextureRegion texture) {
        this.floorTexture = texture;
    }

    public void setEntryTexture(TextureRegion texture) {
        this.entryTexture = texture;
    }

    public void setExitTexture(TextureRegion texture) {
        this.exitTexture = texture;
    }

    public void setTrapTexture(TextureRegion texture) {
        this.trapTexture = texture;
    }

    public void setAutoTileMapper(AutoTileMapper autoTileMapper) {
        this.autoTileMapper = autoTileMapper;
    }

    // Getters
    public Maze getMaze() {
        return maze;
    }

    public Player getPlayer() {
        return player;
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    public List<Collectible> getCollectibles() {
        return collectibles;
    }

    public List<Obstacle> getObstacles() {
        return obstacles;
    }

    public List<Lever> getLevers() {
        return levers;
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public boolean isLevelComplete() {
        return levelComplete;
    }

    public float getElapsedTime() {
        return elapsedTime;
    }

    public int getTotalEnemiesKilled() {
        return totalEnemiesKilled;
    }

    // State control
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    public void setLevelComplete(boolean complete) {
        this.levelComplete = complete;
    }

    /**
     * Disposes of world resources.
     */
    public void dispose() {
        // Entities don't own textures, so nothing to dispose here
        // Textures are managed by the game's asset system
    }
}
