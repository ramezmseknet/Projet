package de.tum.cit.fop.maze.entity.collectible;

import de.tum.cit.fop.maze.audio.AudioManager;
import de.tum.cit.fop.maze.entity.AbstractEntity;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.util.Constants;

/**
 * A power-up collectible that grants temporary abilities.
 * Supports: SPEED_BOOST, SHIELD, FREEZE, MAGNET, DOUBLE_POINTS, INVISIBILITY, TIME_BONUS, REVEAL_MAP
 */
public class PowerUp extends AbstractEntity implements Collectible {
    
    private final CollectibleType type;
    private boolean collected;
    private float duration;
    private float effectStrength;
    
    private float rotationAngle;
    private float glowIntensity;
    private float animTime;
    private float bobOffset;
    
    // Color tints for different power-up types (r, g, b)
    private float[] colorTint;
    
    /**
     * Creates a power-up at the specified tile position.
     * @param type The power-up type
     * @param tileX Tile X position
     * @param tileY Tile Y position
     * @param duration Effect duration in seconds
     */
    public PowerUp(CollectibleType type, int tileX, int tileY, float duration) {
        super(tileX, tileY, Constants.TILE_SIZE * 0.6f, Constants.TILE_SIZE * 0.6f);
        this.type = type;
        this.collected = false;
        this.duration = duration;
        this.effectStrength = getEffectStrengthForType(type);
        
        this.rotationAngle = 0f;
        this.glowIntensity = 1f;
        this.animTime = 0f;
        this.bobOffset = 0f;
        this.colorTint = getColorForType(type);
    }
    
    private float getEffectStrengthForType(CollectibleType type) {
        switch (type) {
            case SPEED_BOOST: return 1.5f;
            case MAGNET: return 150f; // Magnet radius in pixels
            case DOUBLE_POINTS: return 2f; // Multiplier
            case TIME_BONUS: return 30f; // Seconds added
            default: return 1f;
        }
    }
    
    private float[] getColorForType(CollectibleType type) {
        switch (type) {
            case SPEED_BOOST: return new float[]{1f, 0.8f, 0f}; // Yellow
            case SHIELD: return new float[]{0f, 0.5f, 1f}; // Blue
            case FREEZE: return new float[]{0.5f, 0.9f, 1f}; // Ice blue
            case MAGNET: return new float[]{0.8f, 0.2f, 0.8f}; // Purple
            case DOUBLE_POINTS: return new float[]{1f, 0.5f, 0f}; // Orange
            case INVISIBILITY: return new float[]{0.7f, 0.7f, 0.7f}; // Gray
            case TIME_BONUS: return new float[]{0f, 1f, 0.5f}; // Green
            case REVEAL_MAP: return new float[]{1f, 1f, 0f}; // Bright yellow
            default: return new float[]{1f, 1f, 1f}; // White
        }
    }
    
    @Override
    public void update(float deltaTime) {
        if (!collected) {
            // Rotation animation
            rotationAngle += deltaTime * 90f; // 90 degrees per second
            if (rotationAngle >= 360f) rotationAngle -= 360f;
            
            // Glow pulsing
            animTime += deltaTime * 2f;
            glowIntensity = 0.7f + (float) Math.sin(animTime) * 0.3f;
            
            // Bobbing animation
            bobOffset = (float) Math.sin(animTime * 1.5f) * 3f;
        }
        super.update(deltaTime);
    }
    
    @Override
    public void onCollect(Player player) {
        if (!collected) {
            collected = true;
            active = false;
            
            int baseScore = getScoreForType(type);
            int finalScore = player.hasDoublePoints() ? baseScore * 2 : baseScore;
            
            switch (type) {
                case SPEED_BOOST:
                    player.activateSpeedBoost(duration, effectStrength);
                    break;
                case SHIELD:
                    player.activateShield(duration);
                    break;
                case FREEZE:
                    player.activateFreeze(duration);
                    break;
                case MAGNET:
                    player.activateMagnet(duration);
                    break;
                case DOUBLE_POINTS:
                    player.activateDoublePoints(duration);
                    break;
                case INVISIBILITY:
                    player.activateInvisibility(duration);
                    break;
                case TIME_BONUS:
                    // Time bonus adds time to level timer (tracked by player for events)
                    player.addBonusTime(effectStrength);
                    break;
                case REVEAL_MAP:
                    // Reveals the entire map on minimap for duration
                    player.activateMapReveal(duration);
                    break;
                default:
                    break;
            }
            
            player.addScore(finalScore);
            AudioManager.getInstance().playSound("item_collected", 0.3f);
        }
    }
    
    private int getScoreForType(CollectibleType type) {
        switch (type) {
            case SPEED_BOOST: return 75;
            case SHIELD: return 100;
            case FREEZE: return 150;
            case MAGNET: return 100;
            case DOUBLE_POINTS: return 125;
            case INVISIBILITY: return 200;
            case TIME_BONUS: return 50;
            case REVEAL_MAP: return 75;
            default: return 25;
        }
    }
    
    @Override
    public boolean isCollected() {
        return collected;
    }
    
    @Override
    public CollectibleType getType() {
        return type;
    }
    
    public float getDuration() {
        return duration;
    }
    
    public float getEffectStrength() {
        return effectStrength;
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
    
    public float[] getColorTint() {
        return colorTint;
    }
}
