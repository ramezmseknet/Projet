package de.tum.cit.fop.maze.endless;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import de.tum.cit.fop.maze.MazeRunnerGame;
import de.tum.cit.fop.maze.PauseScreen;
import de.tum.cit.fop.maze.ai.AStarPathfinder;
import de.tum.cit.fop.maze.entity.CharacterAnimations;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.entity.collectible.Heart;
import de.tum.cit.fop.maze.entity.collectible.Shield;
import de.tum.cit.fop.maze.entity.collectible.SprintBoost;
import de.tum.cit.fop.maze.entity.enemy.ChaserEnemy;
import de.tum.cit.fop.maze.entity.enemy.Enemy;
import de.tum.cit.fop.maze.entity.enemy.EnemyAnimations;
import de.tum.cit.fop.maze.entity.enemy.PatrolEnemy;
import de.tum.cit.fop.maze.entity.obstacle.MovingObstacle;
import de.tum.cit.fop.maze.entity.obstacle.Trap;
import de.tum.cit.fop.maze.event.SimpleEventBus;
import de.tum.cit.fop.maze.input.Action;
import de.tum.cit.fop.maze.input.InputBindings;
import de.tum.cit.fop.maze.input.JsonInputBindings;
import de.tum.cit.fop.maze.ui.HUD;
import de.tum.cit.fop.maze.ui.Minimap;
import de.tum.cit.fop.maze.world.*;

/**
 * Game screen for endless mode with procedural maze generation,
 * progressive difficulty, and fog of war.
 */
public class EndlessGameScreen implements Screen {

    private final MazeRunnerGame game;
    private final BitmapFont font;

    // Core components
    private GameWorld gameWorld;
    private Maze maze;
    private Camera2DController cameraController;
    private HUD hud;
    private InputBindings inputBindings;
    private SimpleEventBus eventBus;

    // Endless mode specific
    private DifficultyManager difficultyManager;
    private EndlessRunStats runStats;
    private FogOfWarRenderer fogOfWar;
    private Minimap minimap;

    // Game state
    private boolean godMode;
    private float stateTime;
    private InputAdapter gameInputAdapter;
    private OrthographicCamera uiCamera;

    // Wave transition
    private boolean transitioning;
    private float transitionTimer;
    private static final float TRANSITION_DURATION = 2f;

    /**
     * Creates a new endless game screen.
     * @param game The main game instance
     */
    public EndlessGameScreen(MazeRunnerGame game) {
        this(game, "Player", DifficultyManager.DifficultyLevel.NORMAL);
    }

    /**
     * Creates a new endless game screen with specified player name.
     * @param game The main game instance
     * @param playerName The player's name for the leaderboard
     */
    public EndlessGameScreen(MazeRunnerGame game, String playerName) {
        this(game, playerName, DifficultyManager.DifficultyLevel.NORMAL);
    }

    /**
     * Creates a new endless game screen with specified difficulty.
     * @param game The main game instance
     * @param playerName The player's name for the leaderboard
     * @param difficulty Starting difficulty level
     */
    public EndlessGameScreen(MazeRunnerGame game, String playerName, DifficultyManager.DifficultyLevel difficulty) {
        this.game = game;
        this.font = game.getSkin().getFont("font");
        this.stateTime = 0f;
        this.godMode = false;
        this.transitioning = false;
        this.transitionTimer = 0f;

        // Initialize UI camera
        uiCamera = new OrthographicCamera();
        uiCamera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        // Initialize endless mode systems
        this.difficultyManager = new DifficultyManager();
        this.difficultyManager.setBaseDifficulty(difficulty);
        this.runStats = new EndlessRunStats(playerName);
        this.fogOfWar = new FogOfWarRenderer();

        // Initialize input
        this.inputBindings = new JsonInputBindings();
        this.eventBus = new SimpleEventBus();

        // Create input adapter for scroll wheel zoom
        gameInputAdapter = new InputAdapter() {
            @Override
            public boolean scrolled(float amountX, float amountY) {
                cameraController.handleScrollZoom(amountY);
                return true;
            }
        };

        // Generate first wave
        generateNewWave();

        // Setup event listeners
        setupEventListeners();
    }

    private void generateNewWave() {
        // Load level-1 map
        maze = MazeLoader.loadFromFile("maps/level-1.properties");

        // Create game world
        gameWorld = new GameWorld(maze, inputBindings, eventBus);

        // Set up textures
        gameWorld.setFloorTexture(game.getFloorTile());
        gameWorld.setEntryTexture(game.getEntryTile());
        gameWorld.setExitTexture(game.getExitTile());
        gameWorld.setAutoTileMapper(game.getAutoTileMapper());

        // Setup player
        Player player = gameWorld.getPlayer();
        CharacterAnimations playerAnimations = new CharacterAnimations("Swordsman.png", "SwordsmanAttack.png");
        player.setCharacterAnimations(playerAnimations);
        player.setAllDirectionAnimation(game.getCharacterDownAnimation());
        player.applySkillEffects();

        // Initialize fog of war
        fogOfWar.init(maze);

        //  Enable fog of war only from wave 5 onwards
        int currentWave = difficultyManager.getWavesCompleted() + 1;
        if (currentWave >= 5) {
            fogOfWar.setEnabled(true);
            fogOfWar.applyDifficultyScaling(difficultyManager.getWavesCompleted());
        } else {
            fogOfWar.setEnabled(false);
        }

        // Initialize minimap
        if (minimap == null) {
            minimap = new Minimap(150);
        }
        minimap.initFogOfWar(maze);

        // Create camera controller
        cameraController = new Camera2DController(
                Gdx.graphics.getWidth(),
                Gdx.graphics.getHeight()
        );
        cameraController.setTarget(player);
        cameraController.setMaze(maze);
        cameraController.snapToTarget();

        // Create HUD if needed
        if (hud == null) {
            hud = new HUD(font);
        }

        // Spawn entities with difficulty scaling
        spawnEntities();
    }


    /**
     * Spawns entities based on maze data with difficulty scaling.
     */
    private void spawnEntities() {
        int wavesCompleted = difficultyManager.getWavesCompleted();

        // Spawn random hearts - increases with waves
        int heartCount = 3 + wavesCompleted; // Start with 3, add 1 per wave
        spawnRandomCollectibles(heartCount, "heart");

        // Spawn random shields - increases with waves
        int shieldCount = 2 + (wavesCompleted / 2); // Start with 2, add 1 every 2 waves
        spawnRandomCollectibles(shieldCount, "shield");

        // Spawn random speed boosts
        int speedCount = 1 + (wavesCompleted / 3); // Start with 1, add 1 every 3 waves
        spawnRandomCollectibles(speedCount, "speed");

        // Spawn random sprint power-ups
        int sprintCount = 1 + (wavesCompleted / 4); // Start with 1, add 1 every 4 waves
        spawnRandomCollectibles(sprintCount, "sprint");

        // Spawn traps
        for (Vector2 pos : maze.getTrapPositions()) {
            Trap trap = new Trap((int) pos.x, (int) pos.y);
            gameWorld.addObstacle(trap);
        }

        // Spawn moving obstacles
        for (Vector2 pos : maze.getMovingObstaclePositions()) {
            int leftBound = Math.max(1, (int) pos.x - 2);
            int rightBound = Math.min(maze.getWidth() - 2, (int) pos.x + 2);
            MovingObstacle boulder = MovingObstacle.horizontal((int) pos.y, leftBound, rightBound);
            gameWorld.addObstacle(boulder);
        }

        // Spawn enemies with pathfinding and difficulty scaling
        AStarPathfinder pathfinder = new AStarPathfinder(false);
        pathfinder.setMaze(maze);

        float speedMultiplier = difficultyManager.getEnemySpeedMultiplier();
        int extraEnemies = wavesCompleted * 2; // Add 2 enemies per wave

        int enemyIndex = 0;

        // Spawn base enemies from maze positions
        for (Vector2 pos : maze.getEnemySpawns()) {
            spawnEnemy(pos, enemyIndex++, pathfinder, speedMultiplier, wavesCompleted);
        }

        // Spawn additional enemies at random valid positions
        for (int i = 0; i < extraEnemies; i++) {
            Vector2 spawnPos = findRandomSpawnPosition();
            if (spawnPos != null) {
                spawnEnemy(spawnPos, enemyIndex++, pathfinder, speedMultiplier, wavesCompleted);
            }
        }
    }


    private void spawnRandomCollectibles(int count, String type) {
        for (int i = 0; i < count; i++) {
            Vector2 spawnPos = findRandomSpawnPosition();
            if (spawnPos != null) {
                int x = (int) spawnPos.x;
                int y = (int) spawnPos.y;

                switch (type) {
                    case "heart":
                        Heart heart = new Heart(x, y);
                        gameWorld.addCollectible(heart);
                        break;

                    case "shield":
                        Shield shield = new Shield(x, y); // Changed
                        gameWorld.addCollectible(shield);
                        break;

                    case "sprint":
                        SprintBoost sprintBoost =
                                new SprintBoost(x, y);
                        gameWorld.addCollectible(sprintBoost);
                        break;
                }
            }
        }
    }




    /**
     * Spawns a single enemy at the given position.
     */
    private void spawnEnemy(Vector2 pos, int index, AStarPathfinder pathfinder,
                            float speedMultiplier, int wavesCompleted) {
        Enemy enemy;
        // More chasers at higher waves
        boolean isChaser = index % 3 != 0 || wavesCompleted > 5;

        if (isChaser) {
            enemy = new ChaserEnemy("chaser_" + index, (int) pos.x, (int) pos.y);
            enemy.setEnemyAnimations(EnemyAnimations.createChaserAnimations());
        } else {
            enemy = new PatrolEnemy("patrol_" + index, (int) pos.x, (int) pos.y);
            enemy.setEnemyAnimations(EnemyAnimations.createVampireAnimations());
        }

        enemy.setPathfinder(pathfinder);
        enemy.setMaze(maze);
        enemy.setTargetPlayer(gameWorld.getPlayer());

        // Apply speed scaling - increases with each wave
        float waveSpeedBonus = 1.0f + (wavesCompleted * 0.1f); // 10% faster per wave
        enemy.setSpeed(enemy.getSpeed() * speedMultiplier * waveSpeedBonus);

        gameWorld.addEnemy(enemy);
    }

    /**
     * Finds a random valid spawn position for enemies and collectibles.
     */
    private Vector2 findRandomSpawnPosition() {
        java.util.Random random = new java.util.Random();
        int maxAttempts = 100; // Increased attempts

        for (int i = 0; i < maxAttempts; i++) {
            int x = random.nextInt(maze.getWidth() - 2) + 1;
            int y = random.nextInt(maze.getHeight() - 2) + 1;

            // Check if position is valid (not a wall)
            TileType tile = maze.getTileAt(x, y);
            if (tile == TileType.FLOOR || tile == TileType.ENTRY) {
                Vector2 playerPos = gameWorld.getPlayer().getPosition();
                float distance = Vector2.dst(x, y, playerPos.x, playerPos.y);

                // Spawn at least 3 tiles away from player (reduced from 5)
                if (distance > 3f) {
                    return new Vector2(x, y);
                }
            }
        }

        Gdx.app.log("EndlessGameScreen", "Warning: Could not find valid spawn position after " + maxAttempts + " attempts");
        return null; // Could not find valid position
    }

    /**
     * Checks if all enemies in the current wave are defeated.
     */
    private boolean areAllEnemiesDefeated() {
        return gameWorld.getEnemies().isEmpty();
    }

    /**
     * Sets up event listeners for the endless mode.
     */
    private void setupEventListeners() {
        de.tum.cit.fop.maze.audio.AudioManager audio = de.tum.cit.fop.maze.audio.AudioManager.getInstance();

        // Sound effects
        eventBus.subscribe(de.tum.cit.fop.maze.event.PlayerDamagedEvent.class, event -> {
            audio.playSound("player_hurt");
            runStats.onDamageTaken(1);
        });

        eventBus.subscribe(de.tum.cit.fop.maze.event.HeartCollectedEvent.class, event -> {
            Gdx.app.log("EndlessGameScreen", "Heart collected! Count: " + (runStats.getHeartsCollected() + 1));
            audio.playSound("collect_heart");
            runStats.onHeartCollected();
        });

        eventBus.subscribe(de.tum.cit.fop.maze.event.CoinCollectedEvent.class, event -> {
            audio.playSound("collect_coin");
            runStats.onCoinCollected(event.getValue());
        });

        eventBus.subscribe(de.tum.cit.fop.maze.event.EnemyDefeatedEvent.class, event -> {
            runStats.onEnemyDefeated(100);
            // Spawn heart every 3 kills - use tile center position for precise drop
            if (gameWorld.getTotalEnemiesKilled() % 3 == 0) {
                int tileX = event.getDeathTileX();
                int tileY = event.getDeathTileY();
                float worldX = (tileX + 0.5f) * de.tum.cit.fop.maze.util.Constants.TILE_SIZE;
                float worldY = (tileY + 0.5f) * de.tum.cit.fop.maze.util.Constants.TILE_SIZE;
                gameWorld.spawnHeartDrop(worldX, worldY);
            }
        });

        eventBus.subscribe(de.tum.cit.fop.maze.event.LevelCompletedEvent.class, event -> {
            audio.playSound("level_complete");
        });
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        // Handle pause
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

        // Toggle minimap with M key
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            minimap.toggle();
        }

        // Handle transition between waves
        if (transitioning) {
            updateTransition(delta);
        } else {
            updateGame(delta);
        }

        // Render
        renderGame(delta);
    }

    /**
     * Updates game logic during normal gameplay.
     */
    private void updateGame(float delta) {
        // Update difficulty over time
        difficultyManager.update(delta);

        // Update run stats
        runStats.update(delta);

        // Update game world
        gameWorld.update(delta);

        // Update fog of war
        fogOfWar.update(gameWorld.getPlayer());

        // Update minimap exploration
        minimap.updateExploration(gameWorld.getPlayer());

        // Update camera
        cameraController.update(delta);

        // Check for game over - direct health check
        if (!godMode && gameWorld.isGameOver()) {
            Gdx.app.log("EndlessGameScreen", "Game Over - Switching to game over screen");
            game.setScreen(new EndlessGameOverScreen(game, runStats));
            return;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            gameWorld.getPlayer().attack();
        }




        // Check if all enemies are defeated to start new wave
        if (areAllEnemiesDefeated()) {
            startWaveTransition();
        }
    }


    /**
     * Starts transition to next wave.
     */
    private void startWaveTransition() {
        transitioning = true;
        transitionTimer = 0f;

        // Record wave completion
        int waveBonus = 500 * (difficultyManager.getWavesCompleted() + 1);
        runStats.onWaveCompleted(waveBonus);
        difficultyManager.onWaveCompleted();
    }

    /**
     * Updates wave transition animation.
     */
    private void updateTransition(float delta) {
        transitionTimer += delta;

        if (transitionTimer >= TRANSITION_DURATION) {
            transitioning = false;
            generateNewWave();
        }
    }

    /**
     * Renders the game.
     */
    private void renderGame(float delta) {
        ScreenUtils.clear(0.1f, 0.1f, 0.15f, 1);

        // Render world
        game.getSpriteBatch().setProjectionMatrix(cameraController.getCamera().combined);
        game.getSpriteBatch().begin();
        gameWorld.render(game.getSpriteBatch());
        game.getSpriteBatch().end();

        // Render fog of war overlay
        fogOfWar.render(cameraController.getCamera());

        // Render HUD
        hud.render(game.getSpriteBatch(), gameWorld.getPlayer(), maze, false);

        // Render endless mode stats overlay
        renderEndlessHUD();

        // Render minimap
        minimap.render(maze, gameWorld.getPlayer(), getEnemyPositions());

        // Render transition overlay
        if (transitioning) {
            renderTransitionOverlay();
        }
    }

    private void renderEndlessHUD() {
        game.getSpriteBatch().setProjectionMatrix(uiCamera.combined);
        game.getSpriteBatch().begin();

        float x = 10;
        float y = Gdx.graphics.getHeight() - 10;

        // Wave number
        font.setColor(Color.GOLD);
        font.draw(game.getSpriteBatch(), "Wave: " + (difficultyManager.getWavesCompleted() + 1), x, y);

        // Enemies remaining
        int enemiesRemaining = gameWorld.getEnemies().size();
        font.setColor(Color.RED);
        font.draw(game.getSpriteBatch(), "Enemies: " + enemiesRemaining, x, y - 25);

        // Score
        font.setColor(Color.WHITE);
        font.draw(game.getSpriteBatch(), "Score: " + runStats.getScore(), x, y - 50);

        // Time
        font.draw(game.getSpriteBatch(), "Time: " + runStats.getFormattedTime(), x, y - 75);

        // Combo multiplier (if active)
        if (runStats.getComboMultiplier() > 1) {
            font.setColor(Color.CYAN);
            font.draw(game.getSpriteBatch(), "x" + runStats.getComboMultiplier() + " COMBO!", x, y - 100);
        }

        // Difficulty indicator
        font.setColor(Color.ORANGE);
        font.draw(game.getSpriteBatch(), difficultyManager.getDifficultyDescription(),
                Gdx.graphics.getWidth() - 100, y);

        // Vision indicator (fog of war) - only show if enabled
        if (fogOfWar.isEnabled()) {
            font.setColor(Color.GRAY);
            font.draw(game.getSpriteBatch(), "Vision: " + fogOfWar.getVisionRadius(),
                    Gdx.graphics.getWidth() - 100, y - 25);
        }

        font.setColor(Color.WHITE);
        game.getSpriteBatch().end();
    }


    /**
     * Renders wave transition overlay.
     */
    private void renderTransitionOverlay() {
        game.getSpriteBatch().setProjectionMatrix(uiCamera.combined);
        game.getSpriteBatch().begin();

        float centerX = Gdx.graphics.getWidth() / 2f;
        float centerY = Gdx.graphics.getHeight() / 2f;

        font.setColor(Color.GOLD);
        String waveText = "Wave " + (difficultyManager.getWavesCompleted()) + " Complete!";
        font.draw(game.getSpriteBatch(), waveText, centerX - 80, centerY + 30);

        font.setColor(Color.WHITE);
        String nextText = "Preparing Wave " + (difficultyManager.getWavesCompleted() + 1) + "...";
        font.draw(game.getSpriteBatch(), nextText, centerX - 100, centerY - 10);

        font.setColor(Color.WHITE);
        game.getSpriteBatch().end();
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

    /**
     * Gets the game world.
     */
    public GameWorld getGameWorld() {
        return gameWorld;
    }

    /**
     * Gets the camera controller.
     */
    public Camera2DController getCameraController() {
        return cameraController;
    }

    /**
     * Gets the run stats.
     */
    public EndlessRunStats getRunStats() {
        return runStats;
    }

    @Override
    public void resize(int width, int height) {
        cameraController.resize(width, height);
        uiCamera.setToOrtho(false, width, height);
        hud.resize(width, height);
        minimap.resize(width, height);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(gameInputAdapter);
        Gdx.input.setCursorCatched(true);
        // Play gameplay music for endless mode
        de.tum.cit.fop.maze.audio.AudioManager.getInstance().playGameplayMusic();
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
        Gdx.input.setCursorCatched(false);
    }

    @Override
    public void pause() {
        if (gameWorld != null) {
            gameWorld.setPaused(true);
        }
    }

    @Override
    public void resume() {
        if (gameWorld != null) {
            gameWorld.setPaused(false);
        }
    }

    @Override
    public void dispose() {
        if (hud != null) hud.dispose();
        if (gameWorld != null) gameWorld.dispose();
        if (minimap != null) minimap.dispose();
        if (fogOfWar != null) fogOfWar.dispose();
    }
}
