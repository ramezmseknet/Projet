package de.tum.cit.fop.maze;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Array;
import de.tum.cit.fop.maze.audio.AudioManager;
import de.tum.cit.fop.maze.persistence.StatisticsTracker;
import de.tum.cit.fop.maze.ui.TransitionEffect;
import de.tum.cit.fop.maze.world.AutoTileMapper;
import de.tum.cit.fop.maze.world.DifficultyManager;
import de.tum.cit.fop.maze.world.GameMode;
import games.spooky.gdx.nativefilechooser.NativeFileChooser;

/**
 * The MazeRunnerGame class represents the core of the Maze Runner game.
 * It manages the screens and global resources like SpriteBatch and Skin.
 */
public class MazeRunnerGame extends Game {
    // Constants
    private static final String UI_SKIN_PATH = "craft/craftacular-ui.json";
    private static final String CHARACTER_TEXTURE_PATH = "Swordsman.png";
    private static final String DEFAULT_LEVEL = "maps/level-1.properties";
    private static final float TRANSITION_DURATION = 0.3f;

    // Animation constants (Swordsman.png is 384x256, 6 columns x 4 rows = 24 frames)
    private static final int FRAME_WIDTH = 64;
    private static final int FRAME_HEIGHT = 64;
    private static final int ANIMATION_FRAMES = 6;
    private static final float ANIMATION_FRAME_DURATION = 0.1f;

    // Tile textures are now loaded from CastleTiles.png via AutoTileMapper
    
    // Screens
    private MenuScreen menuScreen;
    private GameScreen gameScreen;
    private StatisticsScreen statisticsScreen;

    // Rendering resources
    private SpriteBatch spriteBatch;
    private Skin skin;

    // Character animation
    private Animation<TextureRegion> characterDownAnimation;

    // Tile textures (loaded from CastleTiles.png via AutoTileMapper)
    private TextureRegion floorTile;
    private TextureRegion entryTile;
    private TextureRegion exitTile;

    // Texture resources (for disposal)
    private Texture characterTexture;

    // Autotiling for walls
    private AutoTileMapper autoTileMapper;
    
    // Game systems
    private AudioManager audioManager;
    private TransitionEffect transition;
    private Screen pendingScreen;
    private StatisticsTracker statisticsTracker;
    private DifficultyManager difficultyManager;
    
    // Game state
    private GameMode currentGameMode;
    private int currentLevel;
    private int maxUnlockedLevel;

    /**
     * Constructor for MazeRunnerGame.
     *
     * @param fileChooser The file chooser for the game, typically used in desktop environment.
     */
    public MazeRunnerGame(NativeFileChooser fileChooser) {
        super();
    }

    /**
     * Called when the game is created. Initializes all game resources and systems.
     */
    @Override
    public void create() {
        initializeRenderingResources();
        initializeTextures();
        initializeAudio();
        initializeGameSystems();
        initializeCursor();
        goToMenu();
    }
    
    /**
     * Initializes rendering resources like SpriteBatch and UI Skin.
     */
    private void initializeRenderingResources() {
        spriteBatch = new SpriteBatch();
        skin = new Skin(Gdx.files.internal(UI_SKIN_PATH));
    }
    
    /**
     * Initializes all texture resources including character animation and tiles.
     */
    private void initializeTextures() {
        loadCharacterAnimation();
        loadTiles();
    }
    
    /**
     * Initializes and starts the audio manager.
     */
    private void initializeAudio() {
        audioManager = AudioManager.getInstance();
        audioManager.loadAllAudio();
        audioManager.playMenuMusic();
    }
    
    /**
     * Initializes game systems and state.
     */
    private void initializeGameSystems() {
        transition = new TransitionEffect();
        statisticsTracker = new StatisticsTracker();
        difficultyManager = new DifficultyManager();
        currentGameMode = GameMode.CAMPAIGN;
        currentLevel = 1;
        maxUnlockedLevel = 1;
    }
    
    @Override
    public void render() {
        super.render();
        
        // Handle transition
        if (transition.isActive()) {
            transition.update(Gdx.graphics.getDeltaTime());
            transition.render();
        }
        
        // Switch to pending screen after fade out completes
        if (pendingScreen != null && !transition.isActive()) {
            super.setScreen(pendingScreen);
            pendingScreen = null;
            transition.fadeIn(TRANSITION_DURATION);
        }
    }
    
    /**
     * Sets a screen with a fade transition.
     *
     * @param screen The screen to transition to
     */
    public void setScreenWithTransition(Screen screen) {
        pendingScreen = screen;
        transition.fadeOut(TRANSITION_DURATION, null);
    }

    /**
     * Switches to the menu screen.
     */
    public void goToMenu() {
        if (audioManager != null) {
            audioManager.playMenuMusic();
        }
        setScreen(new MenuScreen(this));
        disposeScreen(gameScreen);
        gameScreen = null;
    }
    
    /**
     * Switches to the level selection screen.
     */
    public void goToLevelSelection() {
        setScreen(new LevelSelectionScreen(this));
        disposeScreen(menuScreen);
        disposeScreen(gameScreen);
        menuScreen = null;
        gameScreen = null;
    }

    /**
     * Switches to the game screen.
     *
     * @param levelFile The path to the level properties file
     */
    public void goToGame(String levelFile) {
        if (audioManager != null) {
            audioManager.playGameplayMusic();
        }
        setScreen(new GameScreen(this, levelFile));
        disposeScreen(menuScreen);
        menuScreen = null;
    }

    /**
     * Switches to the game screen with default level.
     */
    public void goToGame() {
        goToGame(DEFAULT_LEVEL);
    }

    private void initializeCursor() {
        try {
            Pixmap originalPixmap = new Pixmap(Gdx.files.internal("cursor.png"));

            // Scale down to 32x32 instead of up to 64x64
            int targetSize = 32;

            Pixmap resizedPixmap = new Pixmap(targetSize, targetSize, Pixmap.Format.RGBA8888);
            resizedPixmap.setFilter(Pixmap.Filter.BiLinear);

            // Scale down and center
            resizedPixmap.drawPixmap(originalPixmap,
                    0, 0, originalPixmap.getWidth(), originalPixmap.getHeight(),
                    0, 0, targetSize, targetSize);

            originalPixmap.dispose();

            // Hotspot at top-left (0,0) for pointer, or centered (targetSize/2, targetSize/2)
            Cursor cursor = Gdx.graphics.newCursor(resizedPixmap, 0, 0);
            resizedPixmap.dispose();

            Gdx.graphics.setCursor(cursor);
            Gdx.app.log("MazeRunnerGame", "Custom cursor loaded: 32x32");
        } catch (Exception e) {
            Gdx.app.error("MazeRunnerGame", "Could not load cursor.png: " + e.getMessage(), e);
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
        }
    }
    /**
     * Loads the character animation from the character.png file.
     */
    private void loadCharacterAnimation() {
        characterTexture = new Texture(Gdx.files.internal(CHARACTER_TEXTURE_PATH));

        // libGDX internal Array instead of ArrayList because of performance
        Array<TextureRegion> walkFrames = new Array<>(TextureRegion.class);

        // Add all frames to the animation
        for (int col = 0; col < ANIMATION_FRAMES; col++) {
            walkFrames.add(new TextureRegion(characterTexture, col * FRAME_WIDTH, 0, FRAME_WIDTH, FRAME_HEIGHT));
        }

        characterDownAnimation = new Animation<>(ANIMATION_FRAME_DURATION, walkFrames);
    }


    /**
     * Loads all tile textures from CastleTiles.png tileset via AutoTileMapper.
     */
    private void loadTiles() {
        // Initialize autotile mapper for wall variations (loads CastleTiles.png)
        autoTileMapper = new AutoTileMapper();

        // Floor tile from tileset (col 1, row 1)
        floorTile = autoTileMapper.getFloorTile();

        // Entry and exit tiles - to be set from specific assets
        // For now they are null (will fallback to floor texture)
        entryTile = null;
        exitTile = null;
    }

    /**
     * Cleans up resources when the game is disposed.
     */
    @Override
    public void dispose() {
        disposeCurrentScreen();
        disposeRenderingResources();
        disposeTextures();
        disposeGameSystems();
    }
    
    /**
     * Disposes the current screen.
     */
    private void disposeCurrentScreen() {
        Screen currentScreen = getScreen();
        if (currentScreen != null) {
            currentScreen.hide();
            currentScreen.dispose();
        }
    }
    
    /**
     * Disposes rendering resources.
     */
    private void disposeRenderingResources() {
        if (spriteBatch != null) {
            spriteBatch.dispose();
        }
        if (skin != null) {
            skin.dispose();
        }
    }
    
    /**
     * Disposes texture resources.
     */
    private void disposeTextures() {
        if (characterTexture != null) {
            characterTexture.dispose();
        }
        // CastleTiles.png tileset is disposed via autoTileMapper
        if (autoTileMapper != null) {
            autoTileMapper.dispose();
        }
    }
    
    /**
     * Disposes game systems.
     */
    private void disposeGameSystems() {
        if (audioManager != null) {
            audioManager.dispose();
        }
        if (transition != null) {
            transition.dispose();
        }
        if (statisticsTracker != null) {
            statisticsTracker.endSession();
        }
    }
    
    /**
     * Safely disposes a screen if it's not null.
     *
     * @param screen The screen to dispose
     */
    private void disposeScreen(Screen screen) {
        if (screen != null) {
            screen.dispose();
        }
    }

    // Getter methods
    public Skin getSkin() {
        return skin;
    }

    public Animation<TextureRegion> getCharacterDownAnimation() {
        return characterDownAnimation;
    }

    public TextureRegion getFloorTile() {
        return floorTile;
    }

    public TextureRegion getEntryTile() {
        return entryTile;
    }

    public TextureRegion getExitTile() {
        return exitTile;
    }

    public AutoTileMapper getAutoTileMapper() {
        return autoTileMapper;
    }

    public SpriteBatch getSpriteBatch() {
        return spriteBatch;
    }
    
    public StatisticsTracker getStatisticsTracker() {
        return statisticsTracker;
    }
    
    public DifficultyManager getDifficultyManager() {
        return difficultyManager;
    }
    
    public GameMode getCurrentGameMode() {
        return currentGameMode;
    }
    
    public void setCurrentGameMode(GameMode mode) {
        this.currentGameMode = mode;
    }
    
    public int getCurrentLevel() {
        return currentLevel;
    }
    
    public void setCurrentLevel(int level) {
        this.currentLevel = level;
    }
    
    public int getMaxUnlockedLevel() {
        return maxUnlockedLevel;
    }
    
    public void unlockNextLevel() {
        if (currentLevel >= maxUnlockedLevel) {
            maxUnlockedLevel = currentLevel + 1;
        }
    }
    
    public MenuScreen getMenuScreen() {
        if (menuScreen == null) {
            menuScreen = new MenuScreen(this);
        }
        return menuScreen;
    }
    
    /**
     * Switches to the statistics screen.
     */
    public void goToStatistics() {
        if (statisticsScreen == null) {
            statisticsScreen = new StatisticsScreen(this);
        }
        setScreen(statisticsScreen);
    }
}
