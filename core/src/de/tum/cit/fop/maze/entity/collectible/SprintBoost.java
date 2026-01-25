package de.tum.cit.fop.maze.entity.collectible;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import de.tum.cit.fop.maze.audio.AudioManager;
import de.tum.cit.fop.maze.entity.AbstractEntity;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.util.Constants;

/**
 * A power-up that grants the player the ability to sprint for a duration.
 * Without this power-up, the player cannot use the sprint ability (shift key).
 */
public class SprintBoost extends AbstractEntity implements Collectible {

    private static final float SPRINT_DURATION = 30f; // 30 seconds of sprint ability
    private static final int SCORE_VALUE = 100;

    private boolean collected;
    private float rotationAngle;
    private float glowIntensity;
    private float animTime;
    private float bobOffset;

    // Texture for the power-up
    private static Texture sprintTexture;
    private static TextureRegion sprintRegion;

    /**
     * Creates a sprint power-up at the specified tile position.
     * @param tileX Tile X position
     * @param tileY Tile Y position
     */
    public SprintBoost(int tileX, int tileY) {
        super(tileX, tileY, Constants.TILE_SIZE * 0.5f, Constants.TILE_SIZE * 0.5f);
        this.collected = false;
        this.rotationAngle = 0f;
        this.glowIntensity = 1f;
        this.animTime = 0f;
        this.bobOffset = 0f;

        loadTexture();
    }

    /**
     * Loads the sprint power-up texture.
     */
    private void loadTexture() {
        if (sprintTexture == null) {
            try {
                // Try to load sprint powerup icon
                if (Gdx.files.internal("sprint_powerup.png").exists()) {
                    sprintTexture = new Texture(Gdx.files.internal("sprint_powerup.png"));
                    sprintRegion = new TextureRegion(sprintTexture);
                } else {
                    // Fallback: use objects.png row 2, column 0 (a generic powerup icon)
                    Texture objectsTexture = new Texture(Gdx.files.internal("objects.png"));
                    sprintRegion = new TextureRegion(objectsTexture, 0, 16, 16, 16);
                }
            } catch (Exception e) {
                Gdx.app.error("SprintBoost", "Failed to load texture: " + e.getMessage());
            }
        }
    }

    @Override
    public void update(float deltaTime) {
        if (!collected) {
            // Rotation animation
            rotationAngle += deltaTime * 120f; // 120 degrees per second
            if (rotationAngle >= 360f) rotationAngle -= 360f;

            // Glow pulsing (blue tint)
            animTime += deltaTime * 2.5f;
            glowIntensity = 0.6f + (float) Math.sin(animTime) * 0.4f;

            // Bobbing animation
            bobOffset = (float) Math.sin(animTime * 1.5f) * 4f;
        }
        super.update(deltaTime);
    }

    @Override
    public void render(SpriteBatch batch) {
        if (!active || collected) return;

        // Apply blue glow tint
        batch.setColor(0.3f, 0.6f + glowIntensity * 0.4f, 1f, 1f);

        float renderX = position.x + (Constants.TILE_SIZE - width) / 2f;
        float renderY = position.y + (Constants.TILE_SIZE - height) / 2f + bobOffset;

        if (sprintRegion != null) {
            batch.draw(sprintRegion, renderX, renderY, width, height);
        } else {
            // Fallback: draw a simple blue square
            // This is handled by the texture loading
        }

        batch.setColor(Color.WHITE);
    }

    @Override
    public void onCollect(Player player) {
        if (!collected) {
            collected = true;
            active = false;

            // Activate sprint ability for the player
            player.activateSprintAbility(SPRINT_DURATION);

            // Add score
            int finalScore = player.hasDoublePoints() ? SCORE_VALUE * 2 : SCORE_VALUE;
            player.addScore(finalScore);
            AudioManager.getInstance().playSound("item_collected", 0.3f);
        }
    }

    @Override
    public boolean isCollected() {
        return collected;
    }

    @Override
    public CollectibleType getType() {
        return CollectibleType.SPRINT_BOOST;
    }

    public float getRotationAngle() {
        return rotationAngle;
    }

    public float getGlowIntensity() {
        return glowIntensity;
    }

    public float getBobOffset() {
        return bobOffset;
    }

    /**
     * Disposes of shared texture resources.
     */
    public static void disposeTextures() {
        if (sprintTexture != null) {
            sprintTexture.dispose();
            sprintTexture = null;
            sprintRegion = null;
        }
    }
}
