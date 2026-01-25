package de.tum.cit.fop.maze.entity.enemy;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import de.tum.cit.fop.maze.entity.Direction;

import java.util.EnumMap;
import java.util.Map;

/**
 * Enemy animation system that supports multiple sprite sheet layouts.
 *
 * Default layout (mobs.png, 16x16 per frame):
 * - Row 5 (index 4), cols 1-3: going DOWN
 * - Row 6 (index 5), cols 1-3: going LEFT
 * - Row 7 (index 6), cols 1-3: going RIGHT
 * - Row 8 (index 7), cols 1-3: going UP
 */
public class EnemyAnimations {

    public static final int FRAME_WIDTH = 16;
    public static final int FRAME_HEIGHT = 16;

    private static final float WALK_FRAME_DURATION = 0.15f;

    private Texture spriteSheet;
    private Map<Direction, Animation<TextureRegion>> animations;
    private Map<Direction, TextureRegion> idleFrames;

    private Direction currentDirection;
    private float stateTime;
    private boolean isMoving;

    // Configurable sprite sheet parameters
    private int frameWidth;
    private int frameHeight;
    private int framesPerDirection;

    public EnemyAnimations(String spriteSheetPath) {
        this.spriteSheet = new Texture(Gdx.files.internal(spriteSheetPath));
        this.animations = new EnumMap<>(Direction.class);
        this.idleFrames = new EnumMap<>(Direction.class);
        this.currentDirection = Direction.DOWN;
        this.stateTime = 0f;
        this.isMoving = false;
        this.frameWidth = FRAME_WIDTH;
        this.frameHeight = FRAME_HEIGHT;
        this.framesPerDirection = 3;

        buildAnimations();
    }

    /**
     * Creates enemy animations from a custom sprite sheet layout.
     * @param spriteSheetPath Path to the sprite sheet
     * @param frameWidth Width of each frame
     * @param frameHeight Height of each frame
     * @param framesPerDirection Number of animation frames per direction
     * @param downRow Row index for down-facing frames
     * @param leftRow Row index for left-facing frames
     * @param rightRow Row index for right-facing frames
     * @param upRow Row index for up-facing frames
     */
    public EnemyAnimations(String spriteSheetPath, int frameWidth, int frameHeight,
                          int framesPerDirection, int downRow, int leftRow, int rightRow, int upRow) {
        this.spriteSheet = new Texture(Gdx.files.internal(spriteSheetPath));
        this.animations = new EnumMap<>(Direction.class);
        this.idleFrames = new EnumMap<>(Direction.class);
        this.currentDirection = Direction.DOWN;
        this.stateTime = 0f;
        this.isMoving = false;
        this.frameWidth = frameWidth;
        this.frameHeight = frameHeight;
        this.framesPerDirection = framesPerDirection;

        buildDirectionAnimation(Direction.DOWN, downRow, 0);
        buildDirectionAnimation(Direction.LEFT, leftRow, 0);
        buildDirectionAnimation(Direction.RIGHT, rightRow, 0);
        buildDirectionAnimation(Direction.UP, upRow, 0);
    }

    /**
     * Creates enemy animations from a custom sprite sheet layout with configurable start column.
     * @param spriteSheetPath Path to the sprite sheet
     * @param frameWidth Width of each frame
     * @param frameHeight Height of each frame
     * @param framesPerDirection Number of animation frames per direction
     * @param startCol Starting column for frames
     * @param downRow Row index for down-facing frames
     * @param leftRow Row index for left-facing frames
     * @param rightRow Row index for right-facing frames
     * @param upRow Row index for up-facing frames
     */
    public EnemyAnimations(String spriteSheetPath, int frameWidth, int frameHeight,
                          int framesPerDirection, int startCol, int downRow, int leftRow, int rightRow, int upRow) {
        this.spriteSheet = new Texture(Gdx.files.internal(spriteSheetPath));
        this.animations = new EnumMap<>(Direction.class);
        this.idleFrames = new EnumMap<>(Direction.class);
        this.currentDirection = Direction.DOWN;
        this.stateTime = 0f;
        this.isMoving = false;
        this.frameWidth = frameWidth;
        this.frameHeight = frameHeight;
        this.framesPerDirection = framesPerDirection;

        buildDirectionAnimation(Direction.DOWN, downRow, startCol);
        buildDirectionAnimation(Direction.LEFT, leftRow, startCol);
        buildDirectionAnimation(Direction.RIGHT, rightRow, startCol);
        buildDirectionAnimation(Direction.UP, upRow, startCol);
    }

    /**
     * Creates animations for the Vampires1.png sprite sheet.
     * Layout: 4 rows, 6 columns, 64x64 frames
     * - Row 0: DOWN
     * - Row 1: UP
     * - Row 2: LEFT
     * - Row 3: RIGHT
     */
    public static EnemyAnimations createVampireAnimations() {
        return new EnemyAnimations("Vampires1.png", 64, 64, 6, 0, 2, 3, 1);
    }

    /**
     * Creates animations for the ChaserEnemy using mobs.png.
     * Uses columns 4-6 (second character) from the same rows as default.
     * Layout: 16x16 frames, columns 4-6
     * - Row 4: DOWN
     * - Row 5: LEFT
     * - Row 6: RIGHT
     * - Row 7: UP
     */
    public static EnemyAnimations createChaserAnimations() {
        return new EnemyAnimations("mobs.png", 16, 16, 2, 4, 4, 5, 6, 7);
    }

    private void buildAnimations() {
        // Row indices (0-based): row 5 = index 4, row 6 = index 5, etc.
        // Columns 1-3 (0-based: cols 0-2)

        // Down: Row 5 (y = 4 * 16 = 64), cols 0-2
        buildDirectionAnimation(Direction.DOWN, 4, 0);

        // Left: Row 6 (y = 5 * 16 = 80), cols 0-2
        buildDirectionAnimation(Direction.LEFT, 5, 0);

        // Right: Row 7 (y = 6 * 16 = 96), cols 0-2
        buildDirectionAnimation(Direction.RIGHT, 6, 0);

        // Up: Row 8 (y = 7 * 16 = 112), cols 0-2
        buildDirectionAnimation(Direction.UP, 7, 0);
    }

    private void buildDirectionAnimation(Direction dir, int row, int startCol) {
        Array<TextureRegion> frames = new Array<>();

        // Extract frames for this direction
        for (int i = 0; i < framesPerDirection; i++) {
            int x = (startCol + i) * frameWidth;
            int y = row * frameHeight;
            TextureRegion frame = new TextureRegion(spriteSheet, x, y, frameWidth, frameHeight);
            frames.add(frame);
        }

        // Store idle frame (first frame)
        idleFrames.put(dir, frames.get(0));

        // Create looping animation
        Animation<TextureRegion> anim = new Animation<>(WALK_FRAME_DURATION, frames, Animation.PlayMode.LOOP);
        animations.put(dir, anim);
    }
    
    /**
     * Updates animation state.
     */
    public void update(float deltaTime, Direction direction, boolean moving) {
        stateTime += deltaTime;
        
        if (direction != null && direction != Direction.NONE) {
            currentDirection = direction;
        }
        
        this.isMoving = moving;
    }
    
    /**
     * Gets the current frame to render.
     */
    public TextureRegion getCurrentFrame() {
        if (!isMoving) {
            return idleFrames.get(currentDirection);
        }
        
        Animation<TextureRegion> anim = animations.get(currentDirection);
        if (anim != null) {
            return anim.getKeyFrame(stateTime);
        }
        
        return idleFrames.get(Direction.DOWN);
    }
    
    /**
     * Renders the current animation frame.
     */
    public void render(SpriteBatch batch, float x, float y, float width, float height) {
        TextureRegion frame = getCurrentFrame();
        if (frame != null) {
            batch.draw(frame, x, y, width, height);
        }
    }
    
    /**
     * Gets animation for a specific direction.
     */
    public Animation<TextureRegion> getAnimation(Direction direction) {
        return animations.get(direction);
    }
    
    /**
     * Gets idle frame for a specific direction.
     */
    public TextureRegion getIdleFrame(Direction direction) {
        return idleFrames.get(direction);
    }
    
    public Direction getCurrentDirection() {
        return currentDirection;
    }
    
    public void setDirection(Direction direction) {
        if (direction != null && direction != Direction.NONE) {
            this.currentDirection = direction;
        }
    }
    
    public void resetStateTime() {
        this.stateTime = 0f;
    }
    
    public void dispose() {
        if (spriteSheet != null) {
            spriteSheet.dispose();
        }
    }
}
