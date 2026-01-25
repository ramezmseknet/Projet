package de.tum.cit.fop.maze.entity.collectible;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import de.tum.cit.fop.maze.audio.AudioManager;
import de.tum.cit.fop.maze.entity.AbstractEntity;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.util.Constants;

/**
 * A heart collectible that restores one life.
 * Sprites from objects.png row 3 (index 2), columns 0-3.
 */
public class Heart extends AbstractEntity implements Collectible {

    private static final int OBJECT_TILE_SIZE = 16;
    private static final float ANIMATION_SPEED = 8f; // frames per second
    private static final int FRAME_COUNT = 4;

    // Spawn animation constants
    private static final float SPAWN_DURATION = 0.4f;
    private static final float SPAWN_BOUNCE_HEIGHT = 20f;
    private static final float SPAWN_INITIAL_SCALE = 0.2f;

    private boolean collected;
    private float pulseScale;
    private float pulseTime;
    private float animTime;

    // Spawn animation state
    private boolean isSpawning;
    private float spawnTimer;
    private float spawnOffsetY;
    private float spawnScale;

    // Textures
    private static Texture objectsTexture;
    private static TextureRegion[] heartFrames;
    private static boolean texturesLoaded = false;

    /**
     * Creates a heart at the specified tile position.
     * @param tileX Tile X position
     * @param tileY Tile Y position
     */
    public Heart(int tileX, int tileY) {
        this(tileX, tileY, false);
    }

    /**
     * Creates a heart at the specified tile position with optional spawn animation.
     * @param tileX Tile X position
     * @param tileY Tile Y position
     * @param playSpawnAnimation Whether to play the pop/bounce spawn animation
     */
    public Heart(int tileX, int tileY, boolean playSpawnAnimation) {
        super(tileX, tileY, Constants.TILE_SIZE * 0.6f, Constants.TILE_SIZE * 0.6f);
        this.collected = false;
        this.pulseScale = 1f;
        this.pulseTime = 0f;
        this.animTime = 0f;

        // Initialize spawn animation
        this.isSpawning = playSpawnAnimation;
        this.spawnTimer = 0f;
        this.spawnOffsetY = 0f;
        this.spawnScale = playSpawnAnimation ? SPAWN_INITIAL_SCALE : 1f;

        loadTextures();
    }

    /**
     * Loads heart textures from objects.png.
     * Row 3 (index 2), columns 0-3 for heart animation frames.
     */
    private static void loadTextures() {
        if (texturesLoaded) return;

        try {
            objectsTexture = new Texture(Gdx.files.internal("objects.png"));
            int row = 3; // Row 3 is index 3

            // Columns 0-3 - heart animation frames (4 frames total)
            heartFrames = new TextureRegion[FRAME_COUNT];
            for (int i = 0; i < FRAME_COUNT; i++) {
                heartFrames[i] = new TextureRegion(
                    objectsTexture,
                    i * OBJECT_TILE_SIZE, // columns 0-3
                    row * OBJECT_TILE_SIZE,
                    OBJECT_TILE_SIZE,
                    OBJECT_TILE_SIZE
                );
            }

            texturesLoaded = true;
        } catch (Exception e) {
            Gdx.app.error("Heart", "Failed to load heart textures: " + e.getMessage());
        }
    }

    @Override
    public void update(float deltaTime) {
        if (!collected) {
            // Handle spawn animation
            if (isSpawning) {
                updateSpawnAnimation(deltaTime);
            }

            // Pulsing animation (only when not spawning)
            if (!isSpawning) {
                pulseTime += deltaTime * 4f;
                pulseScale = 1f + (float) Math.sin(pulseTime) * 0.1f;
            }

            // Frame animation
            animTime += deltaTime;
        }
        super.update(deltaTime);
    }

    /**
     * Updates the spawn pop/bounce animation.
     */
    private void updateSpawnAnimation(float deltaTime) {
        spawnTimer += deltaTime;
        float progress = Math.min(spawnTimer / SPAWN_DURATION, 1f);

        // Easing: fast start, slow end (ease-out cubic)
        float easedProgress = 1f - (1f - progress) * (1f - progress) * (1f - progress);

        // Scale: grow from small to full size with overshoot
        if (progress < 0.6f) {
            // Grow with overshoot
            float scaleProgress = progress / 0.6f;
            spawnScale = SPAWN_INITIAL_SCALE + (1.3f - SPAWN_INITIAL_SCALE) * scaleProgress;
        } else {
            // Settle back to normal
            float settleProgress = (progress - 0.6f) / 0.4f;
            spawnScale = 1.3f - 0.3f * settleProgress;
        }

        // Bounce: parabolic arc (up then down)
        float bounceProgress = progress * 2f - 1f; // -1 to 1
        spawnOffsetY = SPAWN_BOUNCE_HEIGHT * (1f - bounceProgress * bounceProgress);

        // End spawn animation
        if (progress >= 1f) {
            isSpawning = false;
            spawnScale = 1f;
            spawnOffsetY = 0f;
        }
    }

    /**
     * Renders the heart with texture.
     * @param batch SpriteBatch to draw with
     */
    public void render(SpriteBatch batch) {
        if (collected) return;

        if (heartFrames != null && heartFrames.length > 0) {
            // Check if heart is collectable (would need Player reference)
            // For now, render normally
            int frameIndex = (int) ((animTime * ANIMATION_SPEED) % heartFrames.length);
            TextureRegion texture = heartFrames[frameIndex];

            float totalScale = isSpawning ? spawnScale : (spawnScale * pulseScale);
            float scaledWidth = width * totalScale;
            float scaledHeight = height * totalScale;
            float offsetX = (width - scaledWidth) / 2f;
            float offsetY = (height - scaledHeight) / 2f + spawnOffsetY;

            batch.draw(texture,
                    position.x + offsetX,
                    position.y + offsetY,
                    scaledWidth,
                    scaledHeight);
        }
    }

    @Override
    public void onCollect(Player player) {
        if (!collected && player.getLives() < 3) {
            collected = true;
            active = false;
            player.heal(1);
            player.addScore(50);
            AudioManager.getInstance().playSound("item_collected", 0.3f);
        }
    }

    @Override
    public boolean isCollected() {
        return collected;
    }
    
    @Override
    public CollectibleType getType() {
        return CollectibleType.HEART;
    }
    
    /**
     * Gets the scale for pulsing animation.
     * @return Scale multiplier
     */
    public float getPulseScale() {
        return pulseScale;
    }
    
    /**
     * Gets a heart texture frame.
     * @param index Frame index (0-3)
     * @return Heart texture region
     */
    public static TextureRegion getHeartFrame(int index) {
        loadTextures();
        if (heartFrames != null && index >= 0 && index < heartFrames.length) {
            return heartFrames[index];
        }
        return null;
    }
    
    /**
     * Creates a heart that dropped from an enemy with spawn animation.
     * @param worldX World X position (pixels)
     * @param worldY World Y position (pixels)
     * @return Heart with spawn animation playing
     */
    public static Heart createEnemyDrop(float worldX, float worldY) {
        int tileX = (int) (worldX / Constants.TILE_SIZE);
        int tileY = (int) (worldY / Constants.TILE_SIZE);
        Heart heart = new Heart(tileX, tileY, true);
        // Adjust position to exact drop location (center on the drop point)
        heart.position.x = worldX - heart.width / 2f;
        heart.position.y = worldY - heart.height / 2f;
        return heart;
    }

    /**
     * Checks if the heart is currently playing its spawn animation.
     * @return true if spawn animation is active
     */
    public boolean isSpawning() {
        return isSpawning;
    }

    /**
     * Disposes of shared textures. Call when game exits.
     */
    public static void disposeTextures() {
        if (objectsTexture != null) {
            objectsTexture.dispose();
            objectsTexture = null;
            texturesLoaded = false;
        }
    }
}
