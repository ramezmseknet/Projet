package de.tum.cit.fop.maze.entity.obstacle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import de.tum.cit.fop.maze.entity.AbstractEntity;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.util.Constants;
import de.tum.cit.fop.maze.world.Maze;

/**
 * A moving obstacle (rolling boulder/ball) that patrols between two points.
 * Creative obstacle type: Moves back and forth along a path, forcing
 * players to time their movements carefully.
 * 
 * Can be configured as horizontal or vertical patrols.
 */
public class MovingObstacle extends AbstractEntity implements Obstacle {

    private static final int OBJECT_TILE_SIZE = 16;
    private static final int ANIMATION_FRAMES = 4;
    private static final float FRAME_DURATION = 0.1f;

    // Movement
    private Vector2 startPoint;
    private Vector2 endPoint;
    private float speed;
    private boolean movingToEnd;
    private float pauseDuration;
    private float pauseTimer;
    private boolean paused;

    // Damage
    private int damage;
    private float cooldown;
    private float cooldownTimer;

    // Animation
    private float animTime;
    private static Texture objectsTexture;
    private static TextureRegion[] boulderFrames;
    private static boolean texturesLoaded = false;

    // Visual effects
    private float rotation;
    private float rotationSpeed;

    // Optional maze reference for collision
    @SuppressWarnings("unused")
    private Maze maze;

    /**
     * Creates a moving obstacle that patrols between two tile positions.
     * 
     * @param startTileX Starting tile X
     * @param startTileY Starting tile Y
     * @param endTileX   Ending tile X
     * @param endTileY   Ending tile Y
     */
    public MovingObstacle(int startTileX, int startTileY, int endTileX, int endTileY) {
        super(startTileX, startTileY, Constants.TILE_SIZE * 0.8f, Constants.TILE_SIZE * 0.8f);

        this.startPoint = new Vector2(
                startTileX * Constants.TILE_SIZE + Constants.TILE_SIZE * 0.1f,
                startTileY * Constants.TILE_SIZE + Constants.TILE_SIZE * 0.1f);
        this.endPoint = new Vector2(
                endTileX * Constants.TILE_SIZE + Constants.TILE_SIZE * 0.1f,
                endTileY * Constants.TILE_SIZE + Constants.TILE_SIZE * 0.1f);

        this.speed = 80f; // Pixels per second
        this.movingToEnd = true;
        this.pauseDuration = 0.5f;
        this.pauseTimer = 0f;
        this.paused = false;

        this.damage = 1;
        this.cooldown = 1.0f;
        this.cooldownTimer = 0f;

        this.animTime = 0f;
        this.rotation = 0f;

        // Calculate rotation speed based on movement direction
        Vector2 direction = endPoint.cpy().sub(startPoint).nor();
        this.rotationSpeed = (direction.x != 0) ? 180f : 180f; // Degrees per second

        loadTextures();
    }

    /**
     * Creates a horizontal moving obstacle.
     * 
     * @param tileY      The Y position (row)
     * @param startTileX Starting X position
     * @param endTileX   Ending X position
     * @return A configured horizontal moving obstacle
     */
    public static MovingObstacle horizontal(int tileY, int startTileX, int endTileX) {
        return new MovingObstacle(startTileX, tileY, endTileX, tileY);
    }

    /**
     * Creates a vertical moving obstacle.
     * 
     * @param tileX      The X position (column)
     * @param startTileY Starting Y position
     * @param endTileY   Ending Y position
     * @return A configured vertical moving obstacle
     */
    public static MovingObstacle vertical(int tileX, int startTileY, int endTileY) {
        return new MovingObstacle(tileX, startTileY, tileX, endTileY);
    }

    /**
     * Loads boulder/ball textures.
     */
    private static void loadTextures() {
        if (texturesLoaded)
            return;

        try {
            objectsTexture = new Texture(Gdx.files.internal("objects.png"));
            boulderFrames = new TextureRegion[ANIMATION_FRAMES];

            // Use row 6 (index 5) for boulder animation frames
            int row = 5;
            for (int i = 0; i < ANIMATION_FRAMES; i++) {
                boulderFrames[i] = new TextureRegion(objectsTexture,
                        i * OBJECT_TILE_SIZE, row * OBJECT_TILE_SIZE,
                        OBJECT_TILE_SIZE, OBJECT_TILE_SIZE);
            }

            texturesLoaded = true;
            Gdx.app.log("MovingObstacle", "Loaded boulder textures from objects.png");
        } catch (Exception e) {
            Gdx.app.error("MovingObstacle", "Failed to load boulder textures: " + e.getMessage());
        }
    }

    @Override
    public void update(float deltaTime) {
        animTime += deltaTime;

        if (cooldownTimer > 0) {
            cooldownTimer -= deltaTime;
        }

        // Handle pause at endpoints
        if (paused) {
            pauseTimer += deltaTime;
            if (pauseTimer >= pauseDuration) {
                paused = false;
                pauseTimer = 0f;
            }
            return;
        }

        // Move towards target
        Vector2 target = movingToEnd ? endPoint : startPoint;
        Vector2 direction = target.cpy().sub(position);
        float distance = direction.len();

        if (distance < speed * deltaTime) {
            // Reached target
            position.set(target);
            movingToEnd = !movingToEnd;
            paused = true;
        } else {
            // Move towards target
            direction.nor().scl(speed * deltaTime);
            position.add(direction);

            // Update rotation for visual effect
            rotation += rotationSpeed * deltaTime * (movingToEnd ? 1 : -1);
        }

        bounds.setPosition(position);

        // Update animation frame
        if (boulderFrames != null && boulderFrames.length > 0) {
            int frameIndex = (int) (animTime / FRAME_DURATION) % ANIMATION_FRAMES;
            this.textureRegion = boulderFrames[frameIndex];
        }

        super.update(deltaTime);
    }

    @Override
    public void render(SpriteBatch batch) {
        if (!active || textureRegion == null)
            return;

        // Draw with rotation for rolling effect
        batch.draw(textureRegion,
                position.x, position.y,
                width / 2f, height / 2f, // Origin at center
                width, height,
                1f, 1f, // Scale
                rotation); // Rotation
    }

    @Override
    public int getDamage() {
        return damage;
    }

    @Override
    public void onContact(Player player) {
        if (canDamage() && !player.isInvincible()) {
            player.takeDamage(damage);
            cooldownTimer = cooldown;

            // Knockback effect - push player away from obstacle
            Vector2 knockback = player.getPosition().cpy().sub(getCenter()).nor().scl(30f);
            player.getPosition().add(knockback);
        }
    }

    @Override
    public boolean isLethal() {
        return false;
    }

    @Override
    public boolean canDamage() {
        return cooldownTimer <= 0 && !paused;
    }

    /**
     * Gets the center of this obstacle.
     * 
     * @return Center position
     */
    public Vector2 getCenter() {
        return new Vector2(position.x + width / 2f, position.y + height / 2f);
    }

    /**
     * Sets the movement speed.
     * 
     * @param speed Speed in pixels per second
     */
    public void setSpeed(float speed) {
        this.speed = speed;
    }

    /**
     * Sets the pause duration at endpoints.
     * 
     * @param duration Pause time in seconds
     */
    public void setPauseDuration(float duration) {
        this.pauseDuration = duration;
    }

    /**
     * Sets the damage dealt on contact.
     * 
     * @param damage Damage amount
     */
    public void setDamage(int damage) {
        this.damage = damage;
    }

    /**
     * Sets the maze for collision detection.
     * 
     * @param maze The maze
     */
    public void setMaze(Maze maze) {
        this.maze = maze;
    }

    /**
     * Checks if the obstacle is currently moving.
     * 
     * @return true if moving
     */
    public boolean isMoving() {
        return !paused;
    }

    /**
     * Gets the current movement progress (0-1).
     * 
     * @return Progress from start to end
     */
    public float getProgress() {
        float totalDistance = startPoint.dst(endPoint);
        float currentDistance = position.dst(startPoint);
        return currentDistance / totalDistance;
    }
}
