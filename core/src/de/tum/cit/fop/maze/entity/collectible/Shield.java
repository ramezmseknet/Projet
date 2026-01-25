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
 * A power-up that grants the player a protective shield.
 * The shield blocks one hit of damage before breaking.
 */
public class Shield extends AbstractEntity implements Collectible {

    private static final float SHIELD_DURATION = 10f; // 10 seconds of shield protection
    private static final int SCORE_VALUE = 100;

    private boolean collected;
    private float rotationAngle;
    private float glowIntensity;
    private float animTime;
    private float bobOffset;

    // Texture for the power-up
    private static Texture shieldTexture;
    private static TextureRegion shieldRegion;

    /**
     * Creates a shield power-up at the specified tile position.
     * @param tileX Tile X position
     * @param tileY Tile Y position
     */
    public Shield(int tileX, int tileY) {
        super(tileX, tileY, Constants.TILE_SIZE * 0.5f, Constants.TILE_SIZE * 0.5f);
        this.collected = false;
        this.rotationAngle = 0f;
        this.glowIntensity = 1f;
        this.animTime = 0f;
        this.bobOffset = 0f;

        loadTexture();
    }

    /**
     * Loads the shield power-up texture.
     */
    private void loadTexture() {
        if (shieldTexture == null) {
            try {
                // Try to load shield powerup icon
                if (Gdx.files.internal("shield.png").exists()) {
                    shieldTexture = new Texture(Gdx.files.internal("shield.png"));
                    shieldRegion = new TextureRegion(shieldTexture);
                } else {
                    // Fallback: use objects.png or a default icon
                    Texture objectsTexture = new Texture(Gdx.files.internal("objects.png"));
                    shieldRegion = new TextureRegion(objectsTexture, 0, 32, 16, 16);
                }
            } catch (Exception e) {
                Gdx.app.error("Shield", "Failed to load texture: " + e.getMessage());
            }
        }
    }

    @Override
    public void update(float deltaTime) {
        if (!collected) {
            // Glow pulsing (for size variation)
            animTime += deltaTime * 2f;
            glowIntensity = 0.7f + (float) Math.sin(animTime) * 0.3f;

            // Bobbing animation
            bobOffset = (float) Math.sin(animTime * 1.5f) * 4f;
        }
        super.update(deltaTime);
    }


    @Override
    public void render(SpriteBatch batch) {
        if (!active || collected) return;

        float renderX = position.x + (Constants.TILE_SIZE - width) / 2f;
        float renderY = position.y + (Constants.TILE_SIZE - height) / 2f + bobOffset;

        if (shieldRegion != null) {

            batch.draw(shieldRegion, renderX, renderY, width, height);

        }
    }



    @Override
    public void onCollect(Player player) {
        if (!collected) {
            // Don't collect if player already has a shield
            if (player.hasShield()) {
                return; // Exit without collecting
            }

            collected = true;
            active = false;

            // Activate shield for the player
            player.activateShield(SHIELD_DURATION);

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
        return CollectibleType.SHIELD;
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
        if (shieldTexture != null) {
            shieldTexture.dispose();
            shieldTexture = null;
            shieldRegion = null;
        }
    }
}
