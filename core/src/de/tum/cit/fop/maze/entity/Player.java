package de.tum.cit.fop.maze.entity;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import de.tum.cit.fop.maze.util.Constants;
import de.tum.cit.fop.maze.world.Maze;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The player entity controlled by user input.
 * Handles movement, lives, collected keys, and power-up states.
 */
public class Player extends AbstractEntity {

    // New comprehensive animation system
    private CharacterAnimations characterAnimations;

    // Legacy animation support (for backwards compatibility)
    private Map<Direction, Animation<TextureRegion>> animations;
    private float stateTime;

    // Player stats
    private int lives;
    private int maxLives;
    private float speed;
    private float baseSpeed;

    // Key collection
    private Set<String> collectedKeys;
    private int keysRequired;

    // Power-up states
    private boolean hasShield;
    private float shieldTimer;
    private boolean hasSpeedBoost;
    private float speedBoostTimer;
    private float speedBoostMultiplier;

    // Damage & invincibility
    private boolean isInvincible;
    private float invincibilityTimer;
    private boolean flashRed;
    private float flashTimer;
    private boolean shouldFlash;

    // Movement state
    private Direction facingDirection;
    private boolean isMoving;
    private boolean isRunning;
    private Direction currentMoveDirection;

    // Score & currency
    private int score;
    private int coins;
    private int gems;
    private int totalCoinsCollected;
    private int totalGemsCollected;

    // Additional power-up states
    private boolean hasFreeze;
    private float freezeTimer;
    private boolean hasMagnet;
    private float magnetTimer;
    private boolean hasDoublePoints;
    private float doublePointsTimer;
    private boolean hasInvisibility;
    private float invisibilityTimer;
    private boolean hasMapReveal;
    private float mapRevealTimer;

    // Sprint ability timer - player can only sprint when this is > 0
    private float sprintAbilityTimer;
    private static final float MAX_SPRINT_DURATION = 30f;

    // Corner forgiveness settings (configurable)
    private float cornerForgivenessPadding;
    private float cornerSnapDistance;
    private float cornerSnapSpeed;

    // In Player class, add near the top with other fields:
    private float renderWidth = 100f;
    private float renderHeight = 100f;

    // Attack cooldown
    private float attackCooldown;
    private static final float ATTACK_COOLDOWN_DURATION = 0.7f;


    /**
     * Creates a player at the specified tile position.
     * 
     * @param tileX Starting tile X
     * @param tileY Starting tile Y
     */
    public Player(int tileX, int tileY) {
        super(tileX, tileY, Constants.DEFAULT_PLAYER_WIDTH, Constants.DEFAULT_PLAYER_HEIGHT);

        // Initialize new animation system (null until loaded)
        this.characterAnimations = null;

        // Legacy animation support
        this.animations = new EnumMap<>(Direction.class);
        this.stateTime = 0f;

        this.maxLives = Math.max(1, Constants.DEFAULT_PLAYER_LIVES);
        this.lives = this.maxLives;
        this.baseSpeed = Constants.PLAYER_WALK_SPEED;
        this.speed = baseSpeed;

        this.collectedKeys = new HashSet<>();
        this.keysRequired = 0;

        this.hasShield = false;
        this.shieldTimer = 0f;
        this.hasSpeedBoost = false;
        this.speedBoostTimer = 0f;
        this.speedBoostMultiplier = Constants.PLAYER_RUN_MULTIPLIER;

        this.isInvincible = false;
        this.invincibilityTimer = 0f;
        this.flashRed = false;
        this.flashTimer = 0f;
        this.shouldFlash = false;

        this.facingDirection = Direction.DOWN;
        this.isMoving = false;
        this.isRunning = false;
        this.currentMoveDirection = Direction.NONE;

        this.score = 0;
        this.coins = 0;
        this.gems = 0;
        this.totalCoinsCollected = 0;
        this.totalGemsCollected = 0;

        // Initialize additional power-up states
        this.hasFreeze = false;
        this.freezeTimer = 0f;
        this.hasMagnet = false;
        this.magnetTimer = 0f;
        this.hasDoublePoints = false;
        this.doublePointsTimer = 0f;
        this.hasInvisibility = false;
        this.invisibilityTimer = 0f;

        // Initialize corner forgiveness settings
        this.cornerForgivenessPadding = Constants.CORNER_FORGIVENESS_PADDING;
        this.cornerSnapDistance = Constants.CORNER_SNAP_DISTANCE;
        this.cornerSnapSpeed = Constants.CORNER_SNAP_SPEED;

        // Sprint ability starts at 0 - player must collect powerups to sprint
        this.sprintAbilityTimer = 0f;

        this.attackCooldown = 0f;
    }

    @Override
    public void update(float deltaTime) {
        stateTime += deltaTime;

        // Update new animation system if available
        if (characterAnimations != null) {
            characterAnimations.update(deltaTime, facingDirection, isMoving, isRunning);
        }

        // Update additional power-up timers
        if (hasFreeze) {
            freezeTimer -= deltaTime;
            if (freezeTimer <= 0)
                hasFreeze = false;
        }
        if (hasMagnet) {
            magnetTimer -= deltaTime;
            if (magnetTimer <= 0)
                hasMagnet = false;
        }
        if (hasDoublePoints) {
            doublePointsTimer -= deltaTime;
            if (doublePointsTimer <= 0)
                hasDoublePoints = false;
        }
        if (hasInvisibility) {
            invisibilityTimer -= deltaTime;
            if (invisibilityTimer <= 0)
                hasInvisibility = false;
        }
        if (hasMapReveal) {
            mapRevealTimer -= deltaTime;
            if (mapRevealTimer <= 0)
                hasMapReveal = false;
        }

        // Update sprint ability timer (only decreases when sprinting)
        if (sprintAbilityTimer > 0 && isRunning) {
            sprintAbilityTimer -= deltaTime;
            if (sprintAbilityTimer <= 0) {
                sprintAbilityTimer = 0;
                isRunning = false;
                updateSpeed();
            }
        }

        // Update invincibility timer
        if (isInvincible) {
            invincibilityTimer -= deltaTime;
            if (invincibilityTimer <= 0) {
                isInvincible = false;
                flashRed = false;
                shouldFlash = false;
            } else {
                if (shouldFlash) {
                    flashTimer += deltaTime;
                    if (flashTimer >= 0.1f) {
                        flashRed = !flashRed;
                        flashTimer = 0f;
                    }
                }
            }
        }

        // Update shield timer
        if (hasShield) {
            shieldTimer -= deltaTime;
            if (shieldTimer <= 0) {
                hasShield = false;
            }
        }

        // Update speed boost timer
        if (hasSpeedBoost) {
            speedBoostTimer -= deltaTime;
            if (speedBoostTimer <= 0) {
                hasSpeedBoost = false;
                updateSpeed();
            }
        }

        // Update animation state
        if (!isMoving && characterAnimations == null) {
            stateTime = 0; // Reset animation when not moving (legacy only)
        }

        // Decrease attack cooldown
        if (attackCooldown > 0) {
            attackCooldown -= deltaTime;
        }

        super.update(deltaTime);
    }

    @Override
    public void render(SpriteBatch batch) {
        if (!active) return;

        // Apply color effects
        if (flashRed) {
            batch.setColor(1f, 0.3f, 0.3f, 1f);
        } else if (hasShield) {
            batch.setColor(0.5f, 0.8f, 1f, 1f);
        } else if (hasInvisibility) {
            batch.setColor(1f, 1f, 1f, 0.4f);
        }

        // Calculate render offset to center sprite on collision box
        float offsetX = (renderWidth - width) / 2f;    // (80 - 32) / 2 = 24
        float offsetY = (renderHeight - height) / 2f;  // (80 - 64) / 2 = 8

        if (characterAnimations != null) {
            characterAnimations.render(batch,
                    position.x - offsetX,   // Shift left to center
                    position.y - offsetY,   // Shift down to center
                    renderWidth,            // 80
                    renderHeight);          // 80
        } else {
            TextureRegion frame = getCurrentFrame();
            if (frame != null) {
                batch.draw(frame,
                        position.x - offsetX,
                        position.y - offsetY,
                        renderWidth,
                        renderHeight);
            }
        }

        batch.setColor(Color.WHITE);
    }

    /**
     * Gets the current animation frame based on direction and movement.
     * Uses new animation system if available, otherwise legacy.
     * 
     * @return The current texture region to draw
     */
    private TextureRegion getCurrentFrame() {
        // Try new animation system first
        if (characterAnimations != null) {
            return characterAnimations.getCurrentFrame();
        }

        // Legacy animation lookup
        Animation<TextureRegion> anim = animations.get(facingDirection);
        if (anim != null) {
            return anim.getKeyFrame(stateTime, true);
        }
        return textureRegion; // Fallback to static texture
    }

    /**
     * Triggers an attack animation.
     * 
     * @param attackType 1 for primary attack, 2 for secondary
     */
    /**
     * Triggers an attack animation.
     *
     * @param attackType 1 for primary attack, 2 for secondary
     */
    public void attack(int attackType) {
        // Check if cooldown has finished
        if (attackCooldown > 0) {
            return; // Still on cooldown, ignore attack
        }

        if (characterAnimations != null) {
            characterAnimations.attack(attackType);

            // Play sword sound when attack is triggered
            de.tum.cit.fop.maze.audio.AudioManager.getInstance().playSound("sword_sound", 0.5f);

            // Reset cooldown timer
            attackCooldown = ATTACK_COOLDOWN_DURATION;
        }
    }


    /**
     * Triggers primary attack animation.
     */
    public void attack() {
        attack(1);
    }

    /**
     * Checks if player is currently attacking.
     * 
     * @return true if attack animation is playing
     */
    public boolean isAttacking() {
        return characterAnimations != null && characterAnimations.isAttacking();
    }

    /**
     * Attempts to move the player in a direction.
     * 
     * @param direction The direction to move
     * @param maze      The maze for collision checking
     * @return true if movement was successful
     */
    public boolean tryMove(Direction direction, Maze maze) {
        return tryMove(direction, maze, false);
    }

    /**
     * Attempts to move the player in a direction, considering door state.
     * Sets the movement direction for continuous free movement.
     * 
     * @param direction    The direction to move
     * @param maze         The maze for collision checking (used in updateMovement)
     * @param doorUnlocked Whether the exit door is unlocked
     * @return true if a direction is set
     */
    public boolean tryMove(Direction direction, Maze maze, boolean doorUnlocked) {
        if (direction == Direction.NONE) {
            currentMoveDirection = Direction.NONE;
            isMoving = false;
            return false;
        }

        facingDirection = direction;
        currentMoveDirection = direction;
        return true;
    }

    /**
     * Updates free movement based on current direction and deltaTime.
     * Player moves continuously as long as a direction key is held.
     * Includes corner forgiveness for smooth corridor entry.
     * 
     * @param deltaTime    Frame delta time
     * @param maze         The maze for collision checking
     * @param doorUnlocked Whether the exit door is unlocked
     */
    public void updateMovement(float deltaTime, Maze maze, boolean doorUnlocked) {
        if (currentMoveDirection == Direction.NONE) {
            isMoving = false;
            return;
        }

        // Calculate movement distance based on speed and time
        float moveDistance = speed * deltaTime;
        float moveX = currentMoveDirection.dx * moveDistance;
        float moveY = currentMoveDirection.dy * moveDistance;

        // Calculate new position
        float newX = position.x + moveX;
        float newY = position.y + moveY;

        // Check collision at new position with corner forgiveness
        boolean canMove = checkCollisionWithForgiveness(newX, newY, maze, doorUnlocked);

        if (canMove) {
            // Move freely
            position.x = newX;
            position.y = newY;
            bounds.setPosition(position);
            isMoving = true;

            // Update tile position based on center
            float centerX = newX + width / 2f;
            float centerY = newY + height / 2f;
            tileX = (int) Math.floor(centerX / Constants.TILE_SIZE);
            tileY = (int) Math.floor(centerY / Constants.TILE_SIZE);
        } else {
            // Try corner forgiveness: auto-align to corridor entrance
            boolean aligned = tryCornerForgiveness(deltaTime, moveX, moveY, maze, doorUnlocked);

            if (!aligned) {
                // Fall back to wall sliding if corner forgiveness didn't help
                tryWallSliding(moveX, moveY, maze, doorUnlocked);
            }
        }
    }

    /**
     * Checks collision with configurable padding for leniency.
     * Uses a slightly smaller collision box to allow near-misses.
     */
    private boolean checkCollisionWithForgiveness(float newX, float newY, Maze maze, boolean doorUnlocked) {
        // Use the center of the player to determine which tile they're trying to enter
        float centerX = newX + width / 2f;
        float centerY = newY + height / 2f;
        // Use Math.floor for correct negative coordinate handling (int cast truncates toward zero)
        int newTileX = (int) Math.floor(centerX / Constants.TILE_SIZE);
        int newTileY = (int) Math.floor(centerY / Constants.TILE_SIZE);

        // Check if the new tile is walkable
        boolean canMove = maze.isWalkable(newTileX, newTileY, doorUnlocked);

        if (canMove) {
            // Check corners with forgiveness padding (allows player to be slightly into
            // walls)
            float padding = cornerForgivenessPadding;
            int cornerTileX, cornerTileY;

            // Top-left corner (with padding)
            cornerTileX = (int) Math.floor((newX + padding) / Constants.TILE_SIZE);
            cornerTileY = (int) Math.floor((newY + height - padding) / Constants.TILE_SIZE);
            canMove = canMove && maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked);

            // Top-right corner (with padding)
            cornerTileX = (int) Math.floor((newX + width - padding) / Constants.TILE_SIZE);
            cornerTileY = (int) Math.floor((newY + height - padding) / Constants.TILE_SIZE);
            canMove = canMove && maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked);

            // Bottom-left corner (with padding)
            cornerTileX = (int) Math.floor((newX + padding) / Constants.TILE_SIZE);
            cornerTileY = (int) Math.floor((newY + padding) / Constants.TILE_SIZE);
            canMove = canMove && maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked);

            // Bottom-right corner (with padding)
            cornerTileX = (int) Math.floor((newX + width - padding) / Constants.TILE_SIZE);
            cornerTileY = (int) Math.floor((newY + padding) / Constants.TILE_SIZE);
            canMove = canMove && maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked);
        }

        return canMove;
    }

    /**
     * Attempts corner forgiveness by detecting corridor entrances and
     * auto-aligning.
     * When player is near a corridor but slightly misaligned, nudge them toward the
     * center.
     * 
     * @return true if alignment was applied and movement occurred
     */
    private boolean tryCornerForgiveness(float deltaTime, float moveX, float moveY, Maze maze, boolean doorUnlocked) {
        // Determine if we're moving horizontally or vertically
        boolean movingHorizontal = Math.abs(moveX) > Math.abs(moveY);

        if (movingHorizontal && moveX != 0) {
            // Moving horizontally - check for vertical corridor alignment
            return tryHorizontalCornerForgiveness(deltaTime, moveX, maze, doorUnlocked);
        } else if (moveY != 0) {
            // Moving vertically - check for horizontal corridor alignment
            return tryVerticalCornerForgiveness(deltaTime, moveY, maze, doorUnlocked);
        }

        return false;
    }

    /**
     * Tries to align player when moving horizontally into a corridor.
     * Detects if there's a walkable corridor ahead and nudges player to align.
     */
    private boolean tryHorizontalCornerForgiveness(float deltaTime, float moveX, Maze maze, boolean doorUnlocked) {
        float playerCenterY = position.y + height / 2f;
        int playerTileY = (int) Math.floor(playerCenterY / Constants.TILE_SIZE);

        // Calculate target tile in movement direction
        int targetTileX;
        if (moveX > 0) {
            targetTileX = (int) Math.floor((position.x + width + Math.abs(moveX)) / Constants.TILE_SIZE);
        } else {
            targetTileX = (int) Math.floor((position.x - Math.abs(moveX)) / Constants.TILE_SIZE);
        }

        // Check tiles above and below current position for corridors
        float tileCenterY = playerTileY * Constants.TILE_SIZE + Constants.TILE_SIZE / 2f;
        float offsetFromCenter = playerCenterY - tileCenterY;

        // Check if target tile in current row is walkable
        if (maze.isWalkable(targetTileX, playerTileY, doorUnlocked)) {
            // Corridor exists at current vertical position
            // Check if we need alignment (player not centered on tile)
            if (Math.abs(offsetFromCenter) <= cornerSnapDistance && Math.abs(offsetFromCenter) > 1f) {
                // Nudge toward tile center
                float nudgeAmount = cornerSnapSpeed * deltaTime * Constants.TILE_SIZE;
                float idealY = tileCenterY - height / 2f;

                if (position.y < idealY) {
                    position.y = Math.min(position.y + nudgeAmount, idealY);
                } else {
                    position.y = Math.max(position.y - nudgeAmount, idealY);
                }

                // Now try to move horizontally with adjusted position
                float newX = position.x + moveX;
                if (checkCollisionWithForgiveness(newX, position.y, maze, doorUnlocked)) {
                    position.x = newX;
                    bounds.setPosition(position);
                    isMoving = true;
                    updateTilePosition();
                    return true;
                }
            }
        }

        // Check adjacent rows for corridors we might be trying to enter
        for (int yOffset = -1; yOffset <= 1; yOffset++) {
            if (yOffset == 0)
                continue; // Already checked current row

            int checkTileY = playerTileY + yOffset;
            if (maze.isWalkable(targetTileX, checkTileY, doorUnlocked)) {
                // There's a corridor in an adjacent row
                float corridorCenterY = checkTileY * Constants.TILE_SIZE + Constants.TILE_SIZE / 2f;
                float distToCorridorCenter = Math.abs(playerCenterY - corridorCenterY);

                // If player is close enough to this corridor, nudge them
                if (distToCorridorCenter <= cornerSnapDistance + Constants.TILE_SIZE / 2f) {
                    float nudgeAmount = cornerSnapSpeed * deltaTime * Constants.TILE_SIZE;
                    float idealY = corridorCenterY - height / 2f;

                    // Nudge toward corridor
                    float newY;
                    if (position.y < idealY) {
                        newY = Math.min(position.y + nudgeAmount, idealY);
                    } else {
                        newY = Math.max(position.y - nudgeAmount, idealY);
                    }

                    // Verify the nudge doesn't clip through walls
                    if (checkCollisionWithForgiveness(position.x, newY, maze, doorUnlocked)) {
                        position.y = newY;

                        // Try horizontal movement with new position
                        float newX = position.x + moveX;
                        if (checkCollisionWithForgiveness(newX, position.y, maze, doorUnlocked)) {
                            position.x = newX;
                        }

                        bounds.setPosition(position);
                        isMoving = true;
                        updateTilePosition();
                        return true;
                    }
                }
            }
        }

        return false;
    }

    /**
     * Tries to align player when moving vertically into a corridor.
     * Detects if there's a walkable corridor ahead and nudges player to align.
     */
    private boolean tryVerticalCornerForgiveness(float deltaTime, float moveY, Maze maze, boolean doorUnlocked) {
        float playerCenterX = position.x + width / 2f;
        int playerTileX = (int) Math.floor(playerCenterX / Constants.TILE_SIZE);

        // Calculate target tile in movement direction
        int targetTileY;
        if (moveY > 0) {
            targetTileY = (int) Math.floor((position.y + height + Math.abs(moveY)) / Constants.TILE_SIZE);
        } else {
            targetTileY = (int) Math.floor((position.y - Math.abs(moveY)) / Constants.TILE_SIZE);
        }

        // Check tiles left and right of current position for corridors
        float tileCenterX = playerTileX * Constants.TILE_SIZE + Constants.TILE_SIZE / 2f;
        float offsetFromCenter = playerCenterX - tileCenterX;

        // Check if target tile in current column is walkable
        if (maze.isWalkable(playerTileX, targetTileY, doorUnlocked)) {
            // Corridor exists at current horizontal position
            // Check if we need alignment
            if (Math.abs(offsetFromCenter) <= cornerSnapDistance && Math.abs(offsetFromCenter) > 1f) {
                // Nudge toward tile center
                float nudgeAmount = cornerSnapSpeed * deltaTime * Constants.TILE_SIZE;
                float idealX = tileCenterX - width / 2f;

                if (position.x < idealX) {
                    position.x = Math.min(position.x + nudgeAmount, idealX);
                } else {
                    position.x = Math.max(position.x - nudgeAmount, idealX);
                }

                // Now try to move vertically with adjusted position
                float newY = position.y + moveY;
                if (checkCollisionWithForgiveness(position.x, newY, maze, doorUnlocked)) {
                    position.y = newY;
                    bounds.setPosition(position);
                    isMoving = true;
                    updateTilePosition();
                    return true;
                }
            }
        }

        // Check adjacent columns for corridors
        for (int xOffset = -1; xOffset <= 1; xOffset++) {
            if (xOffset == 0)
                continue;

            int checkTileX = playerTileX + xOffset;
            if (maze.isWalkable(checkTileX, targetTileY, doorUnlocked)) {
                // There's a corridor in an adjacent column
                float corridorCenterX = checkTileX * Constants.TILE_SIZE + Constants.TILE_SIZE / 2f;
                float distToCorridorCenter = Math.abs(playerCenterX - corridorCenterX);

                // If player is close enough to this corridor, nudge them
                if (distToCorridorCenter <= cornerSnapDistance + Constants.TILE_SIZE / 2f) {
                    float nudgeAmount = cornerSnapSpeed * deltaTime * Constants.TILE_SIZE;
                    float idealX = corridorCenterX - width / 2f;

                    // Nudge toward corridor
                    float newX;
                    if (position.x < idealX) {
                        newX = Math.min(position.x + nudgeAmount, idealX);
                    } else {
                        newX = Math.max(position.x - nudgeAmount, idealX);
                    }

                    // Verify the nudge doesn't clip through walls
                    if (checkCollisionWithForgiveness(newX, position.y, maze, doorUnlocked)) {
                        position.x = newX;

                        // Try vertical movement with new position
                        float newY = position.y + moveY;
                        if (checkCollisionWithForgiveness(position.x, newY, maze, doorUnlocked)) {
                            position.y = newY;
                        }

                        bounds.setPosition(position);
                        isMoving = true;
                        updateTilePosition();
                        return true;
                    }
                }
            }
        }

        return false;
    }

    /**
     * Updates tile position based on current position.
     */
    @Override
    protected void updateTilePosition() {
        tileX = (int) Math.floor((position.x + width / 2f) / Constants.TILE_SIZE);
        tileY = (int) Math.floor((position.y + height / 2f) / Constants.TILE_SIZE);
    }

    /**
     * Tries to slide along walls when direct movement is blocked.
     */
    private void tryWallSliding(float moveX, float moveY, Maze maze, boolean doorUnlocked) {
        boolean movedX = false;
        boolean movedY = false;
        float actualMoveX = 0f;
        float actualMoveY = 0f;

        if (moveX != 0) {
            float testX = position.x + moveX;
            if (checkCollisionWithForgiveness(testX, position.y, maze, doorUnlocked)) {
                actualMoveX = moveX;
                position.x = testX;
                movedX = true;
            }
        }

        if (moveY != 0) {
            float testY = position.y + moveY;
            if (checkCollisionWithForgiveness(position.x, testY, maze, doorUnlocked)) {
                actualMoveY = moveY;
                position.y = testY;
                movedY = true;
            }
        }

        if (movedX || movedY) {
            bounds.setPosition(position);
            // Only set isMoving if we moved a significant amount (at least 10% of intended movement)
            float totalMoved = Math.abs(actualMoveX) + Math.abs(actualMoveY);
            float totalIntended = Math.abs(moveX) + Math.abs(moveY);
            isMoving = totalIntended > 0 && (totalMoved / totalIntended) > 0.1f;
            updateTilePosition();
        } else {
            isMoving = false;
        }
    }

    /**
     * Checks if corners are valid for X movement.
     */
    @SuppressWarnings("unused")
    private boolean checkCornersX(float testX, float y, Maze maze, boolean doorUnlocked) {
        float margin = cornerForgivenessPadding;
        int cornerTileX, cornerTileY;

        // Top-left
        cornerTileX = (int) Math.floor((testX + margin) / Constants.TILE_SIZE);
        cornerTileY = (int) Math.floor((y + height - margin) / Constants.TILE_SIZE);
        if (!maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked))
            return false;

        // Top-right
        cornerTileX = (int) Math.floor((testX + width - margin) / Constants.TILE_SIZE);
        if (!maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked))
            return false;

        // Bottom-left
        cornerTileX = (int) Math.floor((testX + margin) / Constants.TILE_SIZE);
        cornerTileY = (int) Math.floor((y + margin) / Constants.TILE_SIZE);
        if (!maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked))
            return false;

        // Bottom-right
        cornerTileX = (int) Math.floor((testX + width - margin) / Constants.TILE_SIZE);
        if (!maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked))
            return false;

        return true;
    }

    /**
     * Checks if corners are valid for Y movement.
     */
    @SuppressWarnings("unused")
    private boolean checkCornersY(float x, float testY, Maze maze, boolean doorUnlocked) {
        float margin = cornerForgivenessPadding;
        int cornerTileX, cornerTileY;

        // Top-left
        cornerTileX = (int) Math.floor((x + margin) / Constants.TILE_SIZE);
        cornerTileY = (int) Math.floor((testY + height - margin) / Constants.TILE_SIZE);
        if (!maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked))
            return false;

        // Top-right
        cornerTileX = (int) Math.floor((x + width - margin) / Constants.TILE_SIZE);
        if (!maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked))
            return false;

        // Bottom-left
        cornerTileX = (int) Math.floor((x + margin) / Constants.TILE_SIZE);
        cornerTileY = (int) Math.floor((testY + margin) / Constants.TILE_SIZE);
        if (!maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked))
            return false;

        // Bottom-right
        cornerTileX = (int) Math.floor((x + width - margin) / Constants.TILE_SIZE);
        if (!maze.isWalkable(cornerTileX, cornerTileY, doorUnlocked))
            return false;

        return true;
    }

    /**
     * Gets the current movement direction.
     * 
     * @return The direction the player is trying to move
     */
    public Direction getCurrentMoveDirection() {
        return currentMoveDirection;
    }

    /**
     * Sets the current movement direction (used by GameWorld input handling).
     * 
     * @param direction The direction to move
     */
    public void setCurrentMoveDirection(Direction direction) {
        this.currentMoveDirection = direction;
        if (direction != Direction.NONE) {
            this.facingDirection = direction;
        } else {
            isMoving = false;
        }
    }

    public boolean takeDamage(int amount) {
        if (isInvincible) {
            return false;
        }

        if (hasShield) {
            isInvincible = true;
            invincibilityTimer = 0.5f;
            shouldFlash = false;
            flashRed = false;
            flashTimer = 0f;
            return false;
        }

        lives -= amount;

        if (lives <= 0) {
            lives = 0;
        } else {
            isInvincible = true;
            invincibilityTimer = Constants.INVINCIBILITY_DURATION;
            shouldFlash = true;
            flashRed = true;
            flashTimer = 0f;
        }

        return true;
    }

    /**
     * Heals the player.
     * 
     * @param amount Amount of lives to restore
     */
    public void heal(int amount) {
        lives = Math.min(lives + amount, maxLives);
    }

    /**
     * Collects a key.
     * 
     * @param keyId Unique identifier for the key
     */
    public void collectKey(String keyId) {
        collectedKeys.add(keyId);
    }

    /**
     * Checks if the player has collected all required keys.
     * 
     * @return true if all keys collected
     */
    public boolean hasAllKeys() {
        return collectedKeys.size() >= keysRequired;
    }

    /**
     * Activates the shield power-up.
     * 
     * @param duration Duration in seconds
     */
    public void activateShield(float duration) {
        hasShield = true;
        shieldTimer = duration;
    }

    /**
     * Activates the speed boost power-up.
     * 
     * @param duration   Duration in seconds
     * @param multiplier Speed multiplier
     */
    public void activateSpeedBoost(float duration, float multiplier) {
        hasSpeedBoost = true;
        speedBoostTimer = duration;
        speedBoostMultiplier = multiplier;
        updateSpeed();
    }

    /**
     * Updates speed based on current state.
     */
    private void updateSpeed() {
        speed = baseSpeed;
        if (isRunning) {
            speed *= Constants.PLAYER_RUN_MULTIPLIER;
        }
        if (hasSpeedBoost) {
            speed *= speedBoostMultiplier;
        }
    }

    /**
     * Sets whether the player is running.
     * Running is only allowed when the player has sprint ability time remaining.
     *
     * @param running true if run key is held
     */
    public void setRunning(boolean running) {
        // Only allow sprinting if there's sprint time available
        if (running && sprintAbilityTimer <= 0) {
            this.isRunning = false;
        } else {
            this.isRunning = running;
        }
        updateSpeed();
    }

    /**
     * Adds to the player's score.
     * 
     * @param points Points to add
     */
    public void addScore(int points) {
        score += points;
    }

    /**
     * Sets an animation for a direction.
     * 
     * @param direction The direction
     * @param animation The animation
     */
    public void setAnimation(Direction direction, Animation<TextureRegion> animation) {
        animations.put(direction, animation);
    }

    /**
     * Sets the same animation for all directions (simple setup).
     * 
     * @param animation The animation to use
     */
    public void setAllDirectionAnimation(Animation<TextureRegion> animation) {
        for (Direction dir : Direction.values()) {
            if (dir != Direction.NONE) {
                animations.put(dir, animation);
            }
        }
    }

    /**
     * Sets the comprehensive character animations system.
     * 
     * @param animations The CharacterAnimations instance
     */
    public void setCharacterAnimations(CharacterAnimations animations) {
        this.characterAnimations = animations;
    }

    /**
     * Gets the character animations system.
     * 
     * @return The CharacterAnimations instance, or null if not set
     */
    public CharacterAnimations getCharacterAnimations() {
        return characterAnimations;
    }

    // Getters
    public int getLives() {
        return lives;
    }

    public int getMaxLives() {
        return maxLives;
    }

    public int getKeysCollected() {
        return collectedKeys.size();
    }

    public int getKeysRequired() {
        return keysRequired;
    }

    public boolean hasShield() {
        return hasShield;
    }

    public boolean hasSpeedBoost() {
        return hasSpeedBoost;
    }

    public boolean isInvincible() {
        return isInvincible;
    }

    public Direction getFacingDirection() {
        return facingDirection;
    }

    public boolean isMoving() {
        return isMoving;
    }

    public boolean isRunning() {
        return isRunning;
    }

    public int getScore() {
        return score;
    }

    public float getSpeed() {
        return speed;
    }

    public Set<String> getCollectedKeys() {
        return new HashSet<>(collectedKeys);
    }

    public boolean isDead() {
        return lives <= 0;
    }

    public float getShieldTimeRemaining() {
        return shieldTimer;
    }

    public float getSpeedBoostTimeRemaining() {
        return speedBoostTimer;
    }

    // Currency getters
    public int getCoins() {
        return coins;
    }

    public int getGems() {
        return gems;
    }

    public int getTotalCoinsCollected() {
        return totalCoinsCollected;
    }

    public int getTotalGemsCollected() {
        return totalGemsCollected;
    }

    // Additional power-up getters
    public boolean hasFreeze() {
        return hasFreeze;
    }

    public boolean hasMagnet() {
        return hasMagnet;
    }

    public boolean hasDoublePoints() {
        return hasDoublePoints;
    }

    public boolean hasInvisibility() {
        return hasInvisibility;
    }

    public float getFreezeTimeRemaining() {
        return freezeTimer;
    }

    public float getMagnetTimeRemaining() {
        return magnetTimer;
    }

    public float getDoublePointsTimeRemaining() {
        return doublePointsTimer;
    }

    public float getInvisibilityTimeRemaining() {
        return invisibilityTimer;
    }

    // Setters
    public void setLives(int lives) {
        this.lives = Math.min(lives, maxLives);
    }

    public void setMaxLives(int maxLives) {
        this.maxLives = maxLives;
    }

    public void setKeysRequired(int keysRequired) {
        this.keysRequired = keysRequired;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public void setMoving(boolean moving) {
        this.isMoving = moving;
    }

    public void setInvincible(boolean invincible) {
        this.isInvincible = invincible;
    }

    // Currency methods
    public void addCoins(int amount) {
        if (amount > 0) {
            coins += amount;
            totalCoinsCollected += amount;
        }
    }

    public void addGems(int amount) {
        if (amount > 0) {
            gems += amount;
            totalGemsCollected += amount;
        }
    }

    public boolean spendCoins(int amount) {
        if (amount > 0 && coins >= amount) {
            coins -= amount;
            return true;
        }
        return false;
    }

    public boolean spendGems(int amount) {
        if (amount > 0 && gems >= amount) {
            gems -= amount;
            return true;
        }
        return false;
    }

    // Power-up activation methods
    public void activateFreeze(float duration) {
        hasFreeze = true;
        freezeTimer = duration;
    }

    public void activateMagnet(float duration) {
        hasMagnet = true;
        magnetTimer = duration;
    }

    public void activateDoublePoints(float duration) {
        hasDoublePoints = true;
        doublePointsTimer = duration;
    }

    public void activateInvisibility(float duration) {
        hasInvisibility = true;
        invisibilityTimer = duration;
    }

    /**
     * Adds bonus time (for TIME_BONUS power-up).
     * The actual time tracking is managed by GameWorld/GameScreen.
     *
     * @param seconds Seconds to add
     * @return The bonus seconds added (for event publishing)
     */
    public float addBonusTime(float seconds) {
        // This is used to signal that time bonus was collected
        // The actual timer management is done by GameScreen/GameWorld
        return seconds;
    }

    /**
     * Activates map reveal (for REVEAL_MAP power-up).
     * Sets a flag that Minimap can check.
     */
    public void activateMapReveal(float duration) {
        hasMapReveal = true;
        mapRevealTimer = duration;
    }

    public boolean hasMapReveal() {
        return hasMapReveal;
    }

    public float getMapRevealTimeRemaining() {
        return mapRevealTimer;
    }

    /**
     * Activates the sprint ability for the specified duration.
     * The player can only sprint while this timer is active.
     *
     * @param duration Duration in seconds
     */
    public void activateSprintAbility(float duration) {
        // Add to existing time, capped at max duration
        sprintAbilityTimer = Math.min(sprintAbilityTimer + duration, MAX_SPRINT_DURATION * 2);
    }

    /**
     * Checks if the player can currently sprint.
     *
     * @return true if sprint ability is available
     */
    public boolean canSprint() {
        return sprintAbilityTimer > 0;
    }

    /**
     * Gets the remaining sprint ability time.
     *
     * @return Time remaining in seconds
     */
    public float getSprintTimeRemaining() {
        return sprintAbilityTimer;
    }

    /**
     * Gets the maximum sprint duration for calculating bar percentage.
     *
     * @return Maximum sprint duration in seconds
     */
    public float getMaxSprintDuration() {
        return MAX_SPRINT_DURATION;
    }

    /**
     * Applies skill tree bonuses to the player.
     * Should be called after player creation and when skills change.
     */
    public void applySkillEffects() {
        de.tum.cit.fop.maze.progression.ProgressionManager progression =
                de.tum.cit.fop.maze.progression.ProgressionManager.getInstance();
        de.tum.cit.fop.maze.progression.SkillTree skillTree = progression.getSkillTree();

        // Speed skills (speed_1, speed_2, speed_3 stack additively)
        float speedBonus = 0f;
        speedBonus += skillTree.getSkillValue("speed_1");
        speedBonus += skillTree.getSkillValue("speed_2");
        speedBonus += skillTree.getSkillValue("speed_3");
        this.baseSpeed = Constants.PLAYER_WALK_SPEED * (1f + speedBonus);
        updateSpeed();

        // Health skills (health_1, health_2, health_3 - take highest unlocked)
        int bonusLives = 0;
        if (skillTree.isUnlocked("health_3")) {
            bonusLives = (int) skillTree.getSkill("health_3").getValue();
        } else if (skillTree.isUnlocked("health_2")) {
            bonusLives = (int) skillTree.getSkill("health_2").getValue();
        } else if (skillTree.isUnlocked("health_1")) {
            bonusLives = (int) skillTree.getSkill("health_1").getValue();
        }
        this.maxLives = Constants.DEFAULT_PLAYER_LIVES + bonusLives;
        // Don't exceed max lives
        if (this.lives > this.maxLives) {
            this.lives = this.maxLives;
        }
    }

    /**
     * Gets the invincibility duration multiplier from skills.
     * @return Multiplier (1.0 = normal, 1.5 = 50% longer)
     */
    public float getInvincibilityMultiplier() {
        de.tum.cit.fop.maze.progression.ProgressionManager progression =
                de.tum.cit.fop.maze.progression.ProgressionManager.getInstance();
        de.tum.cit.fop.maze.progression.SkillTree skillTree = progression.getSkillTree();
        return 1f + skillTree.getSkillValue("invincibility");
    }

    /**
     * Gets the power-up duration multiplier from skills.
     * @return Multiplier (1.0 = normal, 1.25 = 25% longer)
     */
    public float getPowerUpDurationMultiplier() {
        de.tum.cit.fop.maze.progression.ProgressionManager progression =
                de.tum.cit.fop.maze.progression.ProgressionManager.getInstance();
        de.tum.cit.fop.maze.progression.SkillTree skillTree = progression.getSkillTree();
        return 1f + skillTree.getSkillValue("powerup_duration");
    }

    /**
     * Gets the score multiplier from skills.
     * @return Multiplier (1.0 = normal, 1.2 = 20% more)
     */
    public float getScoreMultiplier() {
        de.tum.cit.fop.maze.progression.ProgressionManager progression =
                de.tum.cit.fop.maze.progression.ProgressionManager.getInstance();
        de.tum.cit.fop.maze.progression.SkillTree skillTree = progression.getSkillTree();
        return 1f + skillTree.getSkillValue("bonus_score");
    }

    /**
     * Resets player state for a new game.
     */
    public void reset() {
        lives = maxLives;
        collectedKeys.clear();
        hasShield = false;
        hasSpeedBoost = false;
        isInvincible = false;
        score = 0;
        stateTime = 0;

        // Reset currency
        coins = 0;
        gems = 0;

        // Reset additional power-ups
        hasFreeze = false;
        hasMagnet = false;
        hasDoublePoints = false;
        hasInvisibility = false;
        hasMapReveal = false;
        freezeTimer = 0;
        magnetTimer = 0;
        doublePointsTimer = 0;
        invisibilityTimer = 0;
        mapRevealTimer = 0;

        // Reset sprint ability
        sprintAbilityTimer = 0;

        // Reset animation state
        if (characterAnimations != null) {
            characterAnimations.resetStateTime();
            characterAnimations.setDirection(Direction.DOWN);
        }
    }

    // ==================== Corner Forgiveness Settings ====================

    /**
     * Gets the collision padding for corner forgiveness.
     * 
     * @return Padding in pixels
     */
    public float getCornerForgivenessPadding() {
        return cornerForgivenessPadding;
    }

    /**
     * Sets the collision padding for corner forgiveness.
     * Higher values make collision more lenient.
     * 
     * @param padding Padding in pixels (recommended: 4-10)
     */
    public void setCornerForgivenessPadding(float padding) {
        this.cornerForgivenessPadding = Math.max(0f, Math.min(padding, Constants.TILE_SIZE / 4f));
    }

    /**
     * Gets the snap distance for auto-alignment at corridor entrances.
     * 
     * @return Snap distance in pixels
     */
    public float getCornerSnapDistance() {
        return cornerSnapDistance;
    }

    /**
     * Sets the snap distance for auto-alignment at corridor entrances.
     * Player will be nudged toward corridor center if within this distance.
     * 
     * @param distance Snap distance in pixels (recommended: 8-16)
     */
    public void setCornerSnapDistance(float distance) {
        this.cornerSnapDistance = Math.max(0f, Math.min(distance, Constants.TILE_SIZE / 2f));
    }

    /**
     * Gets the snap speed for auto-alignment.
     * 
     * @return Snap speed multiplier
     */
    public float getCornerSnapSpeed() {
        return cornerSnapSpeed;
    }

    /**
     * Sets the snap speed for auto-alignment.
     * Higher values make the nudge faster.
     * 
     * @param speed Snap speed multiplier (recommended: 5-15)
     */
    public void setCornerSnapSpeed(float speed) {
        this.cornerSnapSpeed = Math.max(1f, Math.min(speed, 20f));
    }

    /**
     * Disposes of player resources.
     */
    public void dispose() {
        if (characterAnimations != null) {
            characterAnimations.dispose();
            characterAnimations = null;
        }
    }
}
