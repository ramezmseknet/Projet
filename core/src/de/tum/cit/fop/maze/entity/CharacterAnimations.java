package de.tum.cit.fop.maze.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import de.tum.cit.fop.maze.audio.AudioManager;

import java.util.EnumMap;
import java.util.Map;

/**
 * Comprehensive character animation system extracted from sprite sheet.
 * Handles movement and combat animations for all 4 directions.
 * 
 * Sprite sheet layout (16x32 per frame, 256x256 total):
 * - Rows 1-4: Movement animations (no weapon)
 * - Rows 5-8: Combat animations (with weapon)
 * 
 * Row 1: Down idle + walk, Up idle + walk
 * Row 2: Left idle + walk, Right idle + walk
 * Row 3: Down run/extra, Up run/extra
 * Row 4: Left run/extra, Right run/extra
 * Row 5-8: Combat versions of above
 */
public class CharacterAnimations {

    // Frame dimensions for both sprite sheets (384x256, 6 columns x 4 rows = 24 frames)
    // Each frame: 64x64 pixels
    public static final int FRAME_WIDTH = 64;
    public static final int FRAME_HEIGHT = 64;
    public static final int SHEET_COLUMNS = 6;
    public static final int SHEET_ROWS = 4;

    // Attack sprite sheet uses same dimensions
    public static final int ATTACK_FRAME_WIDTH = 64;
    public static final int ATTACK_FRAME_HEIGHT = 64;
    public static final int ATTACK_SHEET_COLUMNS = 6;
    public static final int ATTACK_SHEET_ROWS = 4;

    // Animation timing
    private static final float WALK_FRAME_DURATION = 0.12f;
    private static final float RUN_FRAME_DURATION = 0.08f;
    private static final float ATTACK_FRAME_DURATION = 0.1f;
    private static final float IDLE_FRAME_DURATION = 0.3f;

    /**
     * Animation types available.
     */
    public enum AnimationType {
        IDLE,
        WALK,
        RUN,
        ATTACK_1,
        ATTACK_2
    }

    // Texture and regions
    private Texture spriteSheet;
    private Texture attackSpriteSheet;
    private TextureRegion[][] allFrames;
    private TextureRegion[][] attackFrames;

    // Animation maps: Direction -> AnimationType -> Animation
    private Map<Direction, Map<AnimationType, Animation<TextureRegion>>> movementAnimations;
    private Map<Direction, Map<AnimationType, Animation<TextureRegion>>> combatAnimations;

    // Idle frames for each direction
    private Map<Direction, TextureRegion> idleFrames;
    private Map<Direction, TextureRegion> combatIdleFrames;

    // Current state
    private Direction currentDirection;
    private AnimationType currentAnimation;
    private boolean inCombatMode;
    private boolean isAttacking;
    private float stateTime;
    private float attackTime;

    // Flip flag for left direction (if sheet only has right)
    private boolean flipLeftFromRight;

    public CharacterAnimations(String spriteSheetPath) {
        this(spriteSheetPath, null);
    }

    public CharacterAnimations(String spriteSheetPath, String attackSpriteSheetPath) {
        this.spriteSheet = new Texture(Gdx.files.internal(spriteSheetPath));
        if (attackSpriteSheetPath != null && Gdx.files.internal(attackSpriteSheetPath).exists()) {
            this.attackSpriteSheet = new Texture(Gdx.files.internal(attackSpriteSheetPath));
        }
        this.currentDirection = Direction.DOWN;
        this.currentAnimation = AnimationType.IDLE;
        this.inCombatMode = false;
        this.isAttacking = false;
        this.stateTime = 0f;
        this.attackTime = 0f;
        this.flipLeftFromRight = false;

        initializeAnimationMaps();
        extractFramesFromSheet();
        buildAnimations();
    }

    private void initializeAnimationMaps() {
        movementAnimations = new EnumMap<>(Direction.class);
        combatAnimations = new EnumMap<>(Direction.class);
        idleFrames = new EnumMap<>(Direction.class);
        combatIdleFrames = new EnumMap<>(Direction.class);

        for (Direction dir : new Direction[] { Direction.DOWN, Direction.UP, Direction.LEFT, Direction.RIGHT }) {
            movementAnimations.put(dir, new EnumMap<>(AnimationType.class));
            combatAnimations.put(dir, new EnumMap<>(AnimationType.class));
        }
    }

    /**
     * Extracts all frames from the sprite sheet into a 2D array.
     */
    private void extractFramesFromSheet() {
        allFrames = new TextureRegion[SHEET_ROWS][SHEET_COLUMNS];

        for (int row = 0; row < SHEET_ROWS; row++) {
            for (int col = 0; col < SHEET_COLUMNS; col++) {
                allFrames[row][col] = new TextureRegion(
                        spriteSheet,
                        col * FRAME_WIDTH,
                        row * FRAME_HEIGHT,
                        FRAME_WIDTH,
                        FRAME_HEIGHT);
            }
        }

        // Extract attack frames from separate sprite sheet if available
        // Attack sheet has 6 columns x 4 rows (24 frames total), 64x64 per frame
        if (attackSpriteSheet != null) {
            attackFrames = new TextureRegion[ATTACK_SHEET_ROWS][ATTACK_SHEET_COLUMNS];
            for (int row = 0; row < ATTACK_SHEET_ROWS; row++) {
                for (int col = 0; col < ATTACK_SHEET_COLUMNS; col++) {
                    attackFrames[row][col] = new TextureRegion(
                            attackSpriteSheet,
                            col * ATTACK_FRAME_WIDTH,
                            row * ATTACK_FRAME_HEIGHT,
                            ATTACK_FRAME_WIDTH,
                            ATTACK_FRAME_HEIGHT);
                }
            }
        }
    }

    /**
     * Builds all animations from the extracted frames.
     *
     * Layout mapping (based on user's sprite sheet):
     *
     * Both sprite sheets (384x256, 6 columns x 4 rows):
     * ROW 0: DOWN (6 frames)
     * ROW 1: LEFT (6 frames)
     * ROW 2: RIGHT (6 frames)
     * ROW 3: UP (6 frames)
     */
    private void buildAnimations() {
        // === MOVEMENT ANIMATIONS (Rows 0-3, 6 frames each) ===

        // Row 0: Down movement
        buildDirectionalAnimations(Direction.DOWN, 0, 0, false);

        // Row 1: Left movement
        buildDirectionalAnimations(Direction.LEFT, 1, 0, false);

        // Row 2: Right movement
        buildDirectionalAnimations(Direction.RIGHT, 2, 0, false);

        // Row 3: Up movement
        buildDirectionalAnimations(Direction.UP, 3, 0, false);

        // === COMBAT/ATTACK ANIMATIONS ===
        // Same layout: Row 0=Down, Row 1=Left, Row 2=Right, Row 3=Up
        buildCombatAnimations(Direction.DOWN, 0);
        buildCombatAnimations(Direction.LEFT, 1);
        buildCombatAnimations(Direction.RIGHT, 2);
        buildCombatAnimations(Direction.UP, 3);
    }

    /**
     * Builds idle and walk animations for a direction.
     * Uses all 6 frames: frame 0 = idle, frames 0-5 = walk loop
     */
    private void buildDirectionalAnimations(Direction dir, int row, int startCol, boolean flip) {
        // Idle frame (first frame)
        TextureRegion idleFrame = allFrames[row][startCol];
        if (flip) {
            idleFrame = new TextureRegion(idleFrame);
            idleFrame.flip(true, false);
        }
        idleFrames.put(dir, idleFrame);

        // Idle animation (single frame)
        Array<TextureRegion> idleArray = new Array<>();
        idleArray.add(idleFrame);
        Animation<TextureRegion> idleAnim = new Animation<>(IDLE_FRAME_DURATION, idleArray);
        movementAnimations.get(dir).put(AnimationType.IDLE, idleAnim);

        // Walk animation (6 frames: cols 0-5)
        Array<TextureRegion> walkArray = new Array<>();
        for (int i = 0; i < SHEET_COLUMNS; i++) {
            TextureRegion frame = allFrames[row][startCol + i];
            if (flip) {
                frame = new TextureRegion(frame);
                frame.flip(true, false);
            }
            walkArray.add(frame);
        }
        Animation<TextureRegion> walkAnim = new Animation<>(WALK_FRAME_DURATION, walkArray, Animation.PlayMode.LOOP);
        movementAnimations.get(dir).put(AnimationType.WALK, walkAnim);

        // Run uses same frames but faster
        Animation<TextureRegion> runAnim = new Animation<>(RUN_FRAME_DURATION, walkArray, Animation.PlayMode.LOOP);
        movementAnimations.get(dir).put(AnimationType.RUN, runAnim);
    }

    /**
     * Builds combat idle and attack animations for a direction.
     * Uses attack sprite sheet (6 frames per direction) if available,
     * otherwise falls back to main sheet (4 frames).
     *
     * @param dir Direction for the animation
     * @param row Row index in the attack sprite sheet
     */
    private void buildCombatAnimations(Direction dir, int row) {
        // Determine frame count based on which sheet we're using
        int frameCount;
        TextureRegion[][] sourceFrames;

        if (attackFrames != null) {
            sourceFrames = attackFrames;
            frameCount = ATTACK_SHEET_COLUMNS; // 6 frames
        } else {
            sourceFrames = allFrames;
            frameCount = SHEET_COLUMNS; // 4 frames fallback
        }

        // Combat idle frame (first frame)
        combatIdleFrames.put(dir, sourceFrames[row][0]);

        // Combat idle animation
        Array<TextureRegion> idleArray = new Array<>();
        idleArray.add(sourceFrames[row][0]);
        Animation<TextureRegion> idleAnim = new Animation<>(IDLE_FRAME_DURATION, idleArray);
        combatAnimations.get(dir).put(AnimationType.IDLE, idleAnim);

        // Attack animation (all frames in the row)
        Array<TextureRegion> attackArray = new Array<>();
        for (int i = 0; i < frameCount; i++) {
            attackArray.add(sourceFrames[row][i]);
        }
        Animation<TextureRegion> attackAnim = new Animation<>(ATTACK_FRAME_DURATION, attackArray,
                Animation.PlayMode.NORMAL);
        combatAnimations.get(dir).put(AnimationType.ATTACK_1, attackAnim);

        // Attack2 uses same frames
        Animation<TextureRegion> attack2Anim = new Animation<>(ATTACK_FRAME_DURATION, attackArray,
                Animation.PlayMode.NORMAL);
        combatAnimations.get(dir).put(AnimationType.ATTACK_2, attack2Anim);
    }

    /**
     * Updates animation state.
     * 
     * @param deltaTime Frame delta
     * @param direction Current facing direction
     * @param isMoving  Whether the character is moving
     * @param isRunning Whether the character is running
     */
    public void update(float deltaTime, Direction direction, boolean isMoving, boolean isRunning) {
        stateTime += deltaTime;

        // Update direction (only if not NONE)
        if (direction != Direction.NONE) {
            currentDirection = direction;
        }

        // Handle attack completion
        if (isAttacking) {
            attackTime += deltaTime;
            Animation<TextureRegion> attackAnim = getAttackAnimation();
            if (attackAnim != null && attackAnim.isAnimationFinished(attackTime)) {
                isAttacking = false;
                attackTime = 0f;
                inCombatMode = false;
            }
        }

        // Determine current animation type
        if (!isAttacking) {
            if (isMoving) {
                currentAnimation = isRunning ? AnimationType.RUN : AnimationType.WALK;
            } else {
                currentAnimation = AnimationType.IDLE;
            }
        }
    }

    /**
     * Triggers an attack animation.
     * 
     * @param attackType 1 for ATTACK_1, 2 for ATTACK_2
     */
    public void attack(int attackType) {
        if (!isAttacking) {
            isAttacking = true;
            attackTime = 0f;
            inCombatMode = true;
            currentAnimation = (attackType == 2) ? AnimationType.ATTACK_2 : AnimationType.ATTACK_1;
        }

        AudioManager.getInstance().playSound("sword_sound", 0.5f);
    }

    /**
     * Gets the current frame to render.
     */
    public TextureRegion getCurrentFrame() {
        if (isAttacking) {
            Animation<TextureRegion> attackAnim = getAttackAnimation();
            if (attackAnim != null) {
                return attackAnim.getKeyFrame(attackTime);
            }
        }

        Map<Direction, Map<AnimationType, Animation<TextureRegion>>> animMap = inCombatMode ? combatAnimations
                : movementAnimations;

        Map<AnimationType, Animation<TextureRegion>> dirAnims = animMap.get(currentDirection);
        if (dirAnims == null) {
            return idleFrames.get(Direction.DOWN);
        }

        Animation<TextureRegion> anim = dirAnims.get(currentAnimation);
        if (anim == null) {
            // Fallback to idle
            anim = dirAnims.get(AnimationType.IDLE);
        }

        if (anim != null) {
            return anim.getKeyFrame(stateTime);
        }

        // Ultimate fallback
        return idleFrames.get(currentDirection);
    }

    private Animation<TextureRegion> getAttackAnimation() {
        Map<AnimationType, Animation<TextureRegion>> dirAnims = combatAnimations.get(currentDirection);
        if (dirAnims != null) {
            return dirAnims.get(currentAnimation);
        }
        return null;
    }

    /**
     * Renders the current animation frame.
     */
    public void render(SpriteBatch batch, float x, float y) {
        render(batch, x, y, FRAME_WIDTH, FRAME_HEIGHT);
    }

    /**
     * Renders the current animation frame with custom size.
     */
    public void render(SpriteBatch batch, float x, float y, float width, float height) {
        TextureRegion frame = getCurrentFrame();
        if (frame != null) {
            batch.draw(frame, x, y, width, height);
        }
    }

    /**
     * Gets idle frame for a specific direction.
     */
    public TextureRegion getIdleFrame(Direction direction) {
        return idleFrames.get(direction);
    }

    /**
     * Gets combat idle frame for a specific direction.
     */
    public TextureRegion getCombatIdleFrame(Direction direction) {
        return combatIdleFrames.get(direction);
    }

    /**
     * Gets walk animation for a specific direction.
     */
    public Animation<TextureRegion> getWalkAnimation(Direction direction) {
        return movementAnimations.get(direction).get(AnimationType.WALK);
    }

    /**
     * Gets run animation for a specific direction.
     */
    public Animation<TextureRegion> getRunAnimation(Direction direction) {
        return movementAnimations.get(direction).get(AnimationType.RUN);
    }

    /**
     * Gets attack animation for a specific direction.
     */
    public Animation<TextureRegion> getAttackAnimation(Direction direction, int attackNum) {
        AnimationType type = (attackNum == 2) ? AnimationType.ATTACK_2 : AnimationType.ATTACK_1;
        return combatAnimations.get(direction).get(type);
    }

    // State getters
    public Direction getCurrentDirection() {
        return currentDirection;
    }

    public AnimationType getCurrentAnimationType() {
        return currentAnimation;
    }

    public boolean isAttacking() {
        return isAttacking;
    }

    public boolean isInCombatMode() {
        return inCombatMode;
    }

    public float getStateTime() {
        return stateTime;
    }

    // State setters
    public void setDirection(Direction direction) {
        if (direction != Direction.NONE) {
            this.currentDirection = direction;
        }
    }

    public void setCombatMode(boolean combat) {
        this.inCombatMode = combat;
    }

    public void resetStateTime() {
        this.stateTime = 0f;
    }

    /**
     * Disposes of the sprite sheet textures.
     */
    public void dispose() {
        if (spriteSheet != null) {
            spriteSheet.dispose();
        }
        if (attackSpriteSheet != null) {
            attackSpriteSheet.dispose();
        }
    }
}
