package de.tum.cit.fop.maze;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;

import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;

import de.tum.cit.fop.maze.ai.AStarPathfinder;
import de.tum.cit.fop.maze.console.ConsoleContext;
import de.tum.cit.fop.maze.console.DevConsole;
import de.tum.cit.fop.maze.entity.CharacterAnimations;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.entity.collectible.Heart;
import de.tum.cit.fop.maze.entity.collectible.SprintBoost;
import de.tum.cit.fop.maze.entity.enemy.ChaserEnemy;
import de.tum.cit.fop.maze.entity.enemy.Enemy;
import de.tum.cit.fop.maze.entity.enemy.EnemyAnimations;
import de.tum.cit.fop.maze.entity.enemy.PatrolEnemy;
import de.tum.cit.fop.maze.entity.interactable.Lever;
import de.tum.cit.fop.maze.entity.obstacle.MovingObstacle;
import de.tum.cit.fop.maze.entity.obstacle.Trap;
import de.tum.cit.fop.maze.event.SimpleEventBus;
import de.tum.cit.fop.maze.input.Action;
import de.tum.cit.fop.maze.input.InputBindings;
import de.tum.cit.fop.maze.input.JsonInputBindings;
import de.tum.cit.fop.maze.save.GameState;
import de.tum.cit.fop.maze.ui.HUD;
import de.tum.cit.fop.maze.ui.Minimap;
import de.tum.cit.fop.maze.ui.ParticleSystem;

import de.tum.cit.fop.maze.world.Camera2DController;
import de.tum.cit.fop.maze.world.GameWorld;
import de.tum.cit.fop.maze.world.Maze;
import de.tum.cit.fop.maze.world.MazeLoader;
import de.tum.cit.fop.maze.world.TileType;


/**
 * The GameScreen class is responsible for rendering the gameplay screen.
 * It handles the game logic and rendering of the game elements using the new
 * architecture.
 */
public class GameScreen implements Screen, ConsoleContext {

    private final MazeRunnerGame game;
    private final BitmapFont font;

    // New architecture components
    private GameWorld gameWorld;
    private Camera2DController cameraController;
    private HUD hud;
    private InputBindings inputBindings;
    private SimpleEventBus eventBus;

    // Debug and UI components
    private DevConsole devConsole;
    private Minimap minimap;
    private ParticleSystem particleSystem;

    // Debug flags
    private boolean godMode;
    private boolean noclipMode;
    @SuppressWarnings("unused")
    private float speedMultiplier;

    // Level info
    private final String levelFile;
    private Maze maze;

    // UI camera
    private final OrthographicCamera uiCamera;

    private float stateTime;

    // For restoring from save
    private GameState loadedState;

    // Input handling for scroll wheel zoom
    private InputAdapter gameInputAdapter;

    /**
     * Constructor for GameScreen.
     *
     * @param game      The main game class, used to access global resources and
     *                  methods.
     * @param levelFile The path to the level properties file.
     */
    public GameScreen(MazeRunnerGame game, String levelFile) {
        this(game, levelFile, null);
    }

    /**
     * Constructor for GameScreen with a loaded game state.
     *
     * @param game        The main game class, used to access global resources and
     *                    methods.
     * @param levelFile   The path to the level properties file.
     * @param loadedState The saved game state to restore (can be null)
     */
    public GameScreen(MazeRunnerGame game, String levelFile, GameState loadedState) {
        this.game = game;
        this.levelFile = levelFile;
        this.loadedState = loadedState;

        // Get the font from the game's skin
        font = game.getSkin().getFont("font");
        stateTime = loadedState != null ? loadedState.stateTime : 0f;

        // Initialize debug flags
        godMode = false;
        noclipMode = false;
        speedMultiplier = 1.0f;

        // Initialize UI camera
        uiCamera = new OrthographicCamera();
        uiCamera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        // Initialize new architecture
        initializeGame();
    }

    /**
     * Initializes the game world and all components.
     */
    private void initializeGame() {
        // Create input bindings (loads from saved config)
        inputBindings = new JsonInputBindings();

        // Create event bus
        eventBus = new SimpleEventBus();

        // Load maze
        maze = MazeLoader.loadFromFile(levelFile);

        // Create game world
        gameWorld = new GameWorld(maze, inputBindings, eventBus);

        // Set up textures for the world
        gameWorld.setFloorTexture(game.getFloorTile());
        gameWorld.setEntryTexture(game.getEntryTile());
        gameWorld.setExitTexture(game.getExitTile());
        gameWorld.setAutoTileMapper(game.getAutoTileMapper());

        // Set up player animation using new comprehensive animation system
        // Uses SwordsmanAttack.png for attack animations (6 columns x 4 rows)
        Player player = gameWorld.getPlayer();
        CharacterAnimations playerAnimations = new CharacterAnimations("Swordsman.png", "SwordsmanAttack.png");
        player.setCharacterAnimations(playerAnimations);

        // Keep legacy animation as fallback
        player.setAllDirectionAnimation(game.getCharacterDownAnimation());

        // Apply skill tree bonuses (speed, extra lives, etc.)
        player.applySkillEffects();

        // Restore player state from loaded save if available
        if (loadedState != null) {
            player.setPosition(loadedState.playerX, loadedState.playerY);
            player.setLives(loadedState.lives);
            player.setScore(loadedState.score);
            // Mark collected keys
            for (String keyId : loadedState.collectedKeys) {
                player.collectKey(keyId);
            }
        }

        // Create camera controller
        cameraController = new Camera2DController(
                Gdx.graphics.getWidth(),
                Gdx.graphics.getHeight());
        cameraController.setTarget(player);
        cameraController.setMaze(maze);
        cameraController.snapToTarget();

        // Create HUD
        hud = new HUD(font);

        // Create dev console
        devConsole = new DevConsole(font);
        devConsole.setContext(this);

        // Create minimap
        minimap = new Minimap(150);

        // Create particle system
        particleSystem = new ParticleSystem();

        // Create input adapter for scroll wheel zoom AND mouse attacks
        gameInputAdapter = new InputAdapter() {
            @Override
            public boolean scrolled(float amountX, float amountY) {
                // amountY > 0 means scroll down (zoom out), amountY < 0 means scroll up (zoom in)
                cameraController.handleScrollZoom(amountY);
                return true;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                // Left mouse button triggers attack
                if (button == Input.Buttons.LEFT) {
                    Player player = gameWorld.getPlayer();
                    if (player != null) {
                        player.attack();
                    }
                    return true;
                }
                return false;
            }
        };


        // Initialize achievement system
        initializeAchievementSystem();

        // Initialize progression system
        initializeProgressionSystem();

        // Initialize sound event listeners
        setupSoundEventListeners();

        // Spawn entities from maze data
        spawnEntitiesFromMaze();
    }

    /**
     * Sets up event listeners for playing sound effects.
     * Subscribes to game events and triggers appropriate sounds via AudioManager.
     */
    private void setupSoundEventListeners() {
        de.tum.cit.fop.maze.audio.AudioManager audio = de.tum.cit.fop.maze.audio.AudioManager.getInstance();

        // Player damage feedback
        eventBus.subscribe(de.tum.cit.fop.maze.event.PlayerDamagedEvent.class, event -> {
            audio.playSound("player_hurt");
        });

        // Player death
        eventBus.subscribe(de.tum.cit.fop.maze.event.PlayerDeathEvent.class, event -> {
            audio.playSound("player_death");
        });

        // Collectibles
        eventBus.subscribe(de.tum.cit.fop.maze.event.KeyCollectedEvent.class, event -> {
            audio.playSound("collect_key");
        });

        eventBus.subscribe(de.tum.cit.fop.maze.event.HeartCollectedEvent.class, event -> {
            audio.playSound("collect_heart");
        });

        eventBus.subscribe(de.tum.cit.fop.maze.event.CoinCollectedEvent.class, event -> {
            audio.playSound("collect_coin");
        });

        // Interactables
        eventBus.subscribe(de.tum.cit.fop.maze.event.LeverToggledEvent.class, event -> {
            audio.playSound("lever_toggle");
        });

        eventBus.subscribe(de.tum.cit.fop.maze.event.DoorUnlockedEvent.class, event -> {
            audio.playSound("door_unlock");
        });

        // Power-ups
        eventBus.subscribe(de.tum.cit.fop.maze.event.PowerUpActivatedEvent.class, event -> {
            String type = event.getPowerUpType().toLowerCase();
            if (type.contains("speed")) {
                audio.playSound("powerup_speed");
            } else if (type.contains("shield")) {
                audio.playSound("powerup_shield");
            }
        });

        // Game state
        eventBus.subscribe(de.tum.cit.fop.maze.event.LevelCompletedEvent.class, event -> {
            audio.playSound("level_complete");
        });

        eventBus.subscribe(de.tum.cit.fop.maze.event.GameOverEvent.class, event -> {
            audio.playSound("game_over");
        });

        // Enemy defeated - spawn heart drop every 3 kills at tile center
        eventBus.subscribe(de.tum.cit.fop.maze.event.EnemyDefeatedEvent.class, event -> {
            if (gameWorld.getTotalEnemiesKilled() % 3 == 0) {
                int tileX = event.getDeathTileX();
                int tileY = event.getDeathTileY();
                float worldX = (tileX + 0.5f) * de.tum.cit.fop.maze.util.Constants.TILE_SIZE;
                float worldY = (tileY + 0.5f) * de.tum.cit.fop.maze.util.Constants.TILE_SIZE;
                gameWorld.spawnHeartDrop(worldX, worldY);
            }
        });
    }

    /**
     * Initializes the achievement system and subscribes it to game events.
     */
    private void initializeAchievementSystem() {
        de.tum.cit.fop.maze.achievement.AchievementManager achievementManager = de.tum.cit.fop.maze.achievement.AchievementManager
                .getInstance();
        achievementManager.registerEventBus(eventBus);

        // Add listener to show achievements in HUD
        achievementManager.addUnlockListener(achievement -> {
            Gdx.app.log("Achievement", "Unlocked: " + achievement.name);
            // Could trigger HUD notification here
        });
    }

    /**
     * Initializes the progression system for XP and skills.
     */
    private void initializeProgressionSystem() {
        de.tum.cit.fop.maze.progression.ProgressionManager progressionManager = de.tum.cit.fop.maze.progression.ProgressionManager
                .getInstance();

        // Add listener for XP/level events
        progressionManager.addListener(new de.tum.cit.fop.maze.progression.ProgressionListener() {
            @Override
            public void onXPGained(int amount, int currentXP, int xpToNextLevel) {
                Gdx.app.log("Progression",
                        "Gained " + amount + " XP (Current: " + currentXP + "/" + xpToNextLevel + ")");
            }

            @Override
            public void onLevelUp(int newLevel, int skillPoints) {
                Gdx.app.log("Progression",
                        "Level Up! Now level " + newLevel + " with " + skillPoints + " skill points");
            }

            @Override
            public void onSkillUnlocked(de.tum.cit.fop.maze.progression.Skill skill) {
                Gdx.app.log("Progression", "Skill unlocked: " + skill.getName());
            }
        });
    }

    /**
     * Spawns collectibles and obstacles based on maze tile data.
     */
    private void spawnEntitiesFromMaze() {
        // Spawn levers (from what were previously key positions)
        int leverIndex = 0;
        for (Vector2 pos : maze.getKeyPositions()) {
            Lever lever = new Lever("lever_" + leverIndex++, (int) pos.x, (int) pos.y);
            gameWorld.addLever(lever);
        }

        // Spawn hearts
        for (Vector2 pos : maze.getHeartPositions()) {
            Heart heart = new Heart((int) pos.x, (int) pos.y);
            gameWorld.addCollectible(heart);
        }

        // Spawn power-ups
        for (Vector2 pos : maze.getPowerUpPositions()) {
            TileType tile = maze.getTileAt((int) pos.x, (int) pos.y);
            if (tile == TileType.SPRINT_POWERUP) {
                // Sprint power-up enables the sprint ability for 30 seconds
                SprintBoost sprintBoost = new SprintBoost((int) pos.x, (int) pos.y);
                gameWorld.addCollectible(sprintBoost);
            }
        }

        // Spawn traps as entities (optional, for dynamic behavior)
        for (Vector2 pos : maze.getTrapPositions()) {
            Trap trap = new Trap((int) pos.x, (int) pos.y);
            gameWorld.addObstacle(trap);
        }

        // Spawn moving obstacles (boulders)
        for (Vector2 pos : maze.getMovingObstaclePositions()) {
            // Determine patrol range based on maze layout (default horizontal patrol)
            // horizontal(tileY, startTileX, endTileX)
            int leftBound = Math.max(1, (int) pos.x - 2);
            int rightBound = Math.min(maze.getWidth() - 2, (int) pos.x + 2);
            MovingObstacle boulder = MovingObstacle.horizontal((int) pos.y, leftBound, rightBound);
            gameWorld.addObstacle(boulder);
        }

        // Spawn enemies with pathfinding
        AStarPathfinder pathfinder = new AStarPathfinder(false);
        pathfinder.setMaze(maze);
        int enemyIndex = 0;
        for (Vector2 pos : maze.getEnemySpawns()) {
            Enemy enemy;
            // Alternate between patrol and chaser enemies
            if (enemyIndex % 2 == 0) {
                enemy = new PatrolEnemy("patrol_" + enemyIndex, (int) pos.x, (int) pos.y);
                // Use vampire sprite for patrol enemies
                enemy.setEnemyAnimations(EnemyAnimations.createVampireAnimations());
            } else {
                enemy = new ChaserEnemy("chaser_" + enemyIndex, (int) pos.x, (int) pos.y);
                // Use mobs.png columns 4-6 for chaser enemies
                enemy.setEnemyAnimations(EnemyAnimations.createChaserAnimations());
            }
            enemy.setPathfinder(pathfinder);
            enemy.setMaze(maze);
            enemy.setTargetPlayer(gameWorld.getPlayer());
            gameWorld.addEnemy(enemy);
            enemyIndex++;
        }
        gameWorld.spawnRandomCoins(15);
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        // Toggle dev console with grave key
        if (Gdx.input.isKeyJustPressed(Input.Keys.GRAVE)) {
            devConsole.toggle();
        }

        // Toggle minimap with M key
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            minimap.toggle();
        }

        // Handle dev console input
        if (devConsole.isVisible()) {
            devConsole.handleInput();
            // Still render the game but frozen
            renderGame(0);
            devConsole.render(game.getSpriteBatch());
            return;
        }

        // Check for pause
        if (inputBindings.isJustPressed(Action.PAUSE)) {
            game.setScreen(new PauseScreen(game, this));
            return;
        }

        // Handle zoom
        if (inputBindings.isJustPressed(Action.ZOOM_IN)) {
            cameraController.zoomIn();
        }
        if (inputBindings.isJustPressed(Action.ZOOM_OUT)) {
            cameraController.zoomOut();
        }

        // Update game world
        gameWorld.update(delta);

        // Update particles
        particleSystem.update(delta);

        // Update minimap exploration
        minimap.updateExploration(gameWorld.getPlayer());

        // Update camera
        cameraController.update(delta);

        // Check for game over (skip if god mode)
        if (!godMode && gameWorld.isGameOver()) {
            game.setScreen(new GameOverScreen(game, levelFile));
            dispose();
            return;
        }

        // Check for level complete
        if (gameWorld.isLevelComplete()) {
            Player player = gameWorld.getPlayer();
            // Extract level number from levelFile (e.g., "maps/level-3.properties" -> 3)
            int levelNumber = extractLevelNumber(levelFile);
            game.setScreen(new FinishScreen(game, levelNumber, stateTime, player.getLives(), player.getScore()));
            dispose();
            return;
        }

        // Render the game
        renderGame(delta);
    }

    /**
     * Renders the game world and UI.
     */
    private void renderGame(float delta) {
        // Clear screen
        ScreenUtils.clear(0.1f, 0.1f, 0.15f, 1);

        // Render world
        game.getSpriteBatch().setProjectionMatrix(cameraController.getCamera().combined);
        game.getSpriteBatch().begin();
        gameWorld.render(game.getSpriteBatch());
        game.getSpriteBatch().end();

        // Render particles in world space
        particleSystem.render(cameraController.getCamera());

        // Render HUD with door unlock state from lever
        hud.render(game.getSpriteBatch(), gameWorld.getPlayer(), maze, gameWorld.isAnyLeverOpen());

        // Render minimap
        minimap.render(maze, gameWorld.getPlayer(), getEnemyPositions());
    }

    /**
     * Gets enemy positions for minimap rendering.
     */
    private Vector2[] getEnemyPositions() {
        java.util.List<Enemy> enemies = gameWorld.getEnemies();
        Vector2[] positions = new Vector2[enemies.size()];
        for (int i = 0; i < enemies.size(); i++) {
            positions[i] = enemies.get(i).getPosition();
        }
        return positions;
    }

    @Override
    public void resize(int width, int height) {
        cameraController.resize(width, height);
        uiCamera.setToOrtho(false, width, height);
        hud.resize(width, height);
        minimap.resize(width, height);
    }

    @Override
    public void pause() {
        gameWorld.setPaused(true);
    }

    @Override
    public void resume() {
        gameWorld.setPaused(false);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(gameInputAdapter);
        Gdx.input.setCursorCatched(true);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
        Gdx.input.setCursorCatched(false);
    }

    @Override
    public void dispose() {
        if (hud != null) {
            hud.dispose();
        }
        if (gameWorld != null) {
            gameWorld.dispose();
        }
        if (devConsole != null) {
            devConsole.dispose();
        }
        if (minimap != null) {
            minimap.dispose();
        }
        if (particleSystem != null) {
            particleSystem.dispose();
        }
    }

    /**
     * Gets the game world (for pause screen rendering).
     * 
     * @return The game world
     */
    public GameWorld getGameWorld() {
        return gameWorld;
    }

    /**
     * Gets the camera controller.
     * 
     * @return The camera controller
     */
    public Camera2DController getCameraController() {
        return cameraController;
    }

    /**
     * Gets the maze.
     * 
     * @return The maze
     */
    public Maze getMaze() {
        return maze;
    }

    /**
     * Creates a GameState from the current game state for saving.
     * 
     * @return The current game state
     */
    public GameState createGameState() {
        Player player = gameWorld.getPlayer();

        GameState state = new GameState(
                levelFile,
                player.getPosition().x,
                player.getPosition().y,
                player.getLives());

        state.stateTime = stateTime;
        state.score = player.getScore();
        state.playTime = (long) (stateTime * 1000); // Convert seconds to milliseconds

        // Add collected keys
        for (String keyId : player.getCollectedKeys()) {
            state.addCollectedKey(keyId);
        }

        return state;
    }

    /**
     * Gets the particle system for external effects.
     */
    public ParticleSystem getParticleSystem() {
        return particleSystem;
    }

    // ==================== ConsoleContext Implementation ====================

    @Override
    public Player getPlayer() {
        return gameWorld != null ? gameWorld.getPlayer() : null;
    }

    @Override
    public boolean toggleGodMode() {
        godMode = !godMode;
        if (godMode && gameWorld.getPlayer() != null) {
            gameWorld.getPlayer().setInvincible(true);
        }
        return godMode;
    }

    @Override
    public boolean toggleNoclip() {
        noclipMode = !noclipMode;
        // Noclip would be handled in collision detection
        return noclipMode;
    }

    @Override
    public void setSpeedMultiplier(float multiplier) {
        this.speedMultiplier = multiplier;
        // Apply to player if available
    }

    @Override
    public void teleportPlayer(int tileX, int tileY) {
        if (gameWorld.getPlayer() != null) {
            gameWorld.getPlayer().setTilePosition(tileX, tileY);
            cameraController.snapToTarget();
        }
    }

    @Override
    public void spawnEntity(String type, int tileX, int tileY) {
        switch (type.toLowerCase()) {
            case "enemy":
            case "chaser":
                ChaserEnemy chaser = new ChaserEnemy("console_chaser", tileX, tileY);
                chaser.setAnimation(game.getCharacterDownAnimation());
                chaser.setMaze(maze);
                chaser.setTargetPlayer(gameWorld.getPlayer());
                gameWorld.addEnemy(chaser);
                break;
            case "patrol":
                PatrolEnemy patrol = new PatrolEnemy("console_patrol", tileX, tileY);
                patrol.setAnimation(game.getCharacterDownAnimation());
                patrol.setMaze(maze);
                gameWorld.addEnemy(patrol);
                break;
            case "lever":
                Lever lever = new Lever("console_lever_" + System.currentTimeMillis(), tileX, tileY);
                gameWorld.addLever(lever);
                break;
            case "heart":
                Heart heart = new Heart(tileX, tileY);
                gameWorld.addCollectible(heart);
                break;
            case "trap":
                Trap trap = new Trap(tileX, tileY);
                gameWorld.addObstacle(trap);
                break;
        }
    }

    @Override
    public int killAllEnemies() {
        java.util.List<Enemy> enemies = gameWorld.getEnemies();
        int count = enemies.size();
        for (Enemy enemy : enemies) {
            enemy.setActive(false);
        }
        return count;
    }

    @Override
    public void loadLevel(String levelPath) {
        game.goToGame(levelPath);
    }

    @Override
    public void completeLevel() {
        Player player = gameWorld.getPlayer();
        int levelNumber = extractLevelNumber(levelFile);
        game.setScreen(new FinishScreen(game, levelNumber, stateTime, player.getLives(), player.getScore()));
    }

    /**
     * Extracts level number from level file path.
     * e.g., "maps/level-3.properties" -> 3
     *
     * @param levelFilePath The level file path
     * @return The level number, or 1 if not found
     */
    private int extractLevelNumber(String levelFilePath) {
        try {
            // Try to extract number from filename like "level-3" or "level3"
            String filename = levelFilePath.substring(levelFilePath.lastIndexOf('/') + 1);
            String[] parts = filename.replace(".properties", "").split("-");
            if (parts.length >= 2) {
                return Integer.parseInt(parts[1]);
            }
            // Try to find any digit in the filename
            for (char c : filename.toCharArray()) {
                if (Character.isDigit(c)) {
                    return Character.getNumericValue(c);
                }
            }
        } catch (Exception e) {
            // Ignore parsing errors
        }
        return 1; // Default to level 1
    }
}