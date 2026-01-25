package de.tum.cit.fop.maze.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.world.Maze;

/**
 * Heads-Up Display showing player stats during gameplay.
 * Displays lives and direction to nearest exit.
 */
@SuppressWarnings("unused")
public class HUD {

    // Object sprite constants (16x16 tiles)
    private static final int OBJECT_TILE_SIZE = 16;
    private static final int HEART_FRAME_COUNT = 2; // Columns 4-9 inclusive (indices 3-8)

    private final OrthographicCamera camera;
    private final BitmapFont font;
    private final GlyphLayout layout;
    private final ShapeRenderer shapeRenderer;

    // Textures
    private Texture objectsTexture;
    private TextureRegion[] heartFrames; // Heart icons for different states
    private TextureRegion arrowIcon;

    // Layout settings
    private float padding;
    private float iconSize;
    private float spacing;

    // Colors
    private final Color heartColor = new Color(1f, 0.3f, 0.3f, 1f);
    private final Color arrowColor = new Color(0.3f, 1f, 0.3f, 1f);
    private final Color textColor = Color.WHITE;
    private final Color shadowColor = new Color(0, 0, 0, 0.5f);
    private final Color sprintBarColor = new Color(0.2f, 0.6f, 1f, 1f);
    private final Color sprintBarBgColor = new Color(0.1f, 0.2f, 0.4f, 0.7f);

    /**
     * Creates a new HUD.
     * 
     * @param font The font to use for text
     */
    public HUD(BitmapFont font) {
        this.camera = new OrthographicCamera();
        this.font = font;
        this.layout = new GlyphLayout();
        this.shapeRenderer = new ShapeRenderer();

        this.padding = 20f;
        this.iconSize = 32f;
        this.spacing = 10f;

        // Load heart icons from objects.png
        loadObjectTextures();

        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    /**
     * Loads textures from objects.png sprite sheet.
     * Row 1 (index 0), columns 4-9 (indices 3-8) for heart icons.
     */
    private void loadObjectTextures() {
        try {
            objectsTexture = new Texture(Gdx.files.internal("objects.png"));

            // Load only 2 heart frames: full and empty
            heartFrames = new TextureRegion[HEART_FRAME_COUNT];
            int row = 0; // Row 1 is index 0

            // Full heart - Row 1, Column 4 (index 3)
            heartFrames[0] = new TextureRegion(
                    objectsTexture,
                    4 * OBJECT_TILE_SIZE, // Column 4 = index 3
                    0 * OBJECT_TILE_SIZE, // Row 1 = index 0
                    OBJECT_TILE_SIZE,
                    OBJECT_TILE_SIZE);

            // Empty heart - Row 1, Column 9 (index 8)
            heartFrames[1] = new TextureRegion(
                    objectsTexture,
                    8 * OBJECT_TILE_SIZE, // Column 9 = index 8
                    0 * OBJECT_TILE_SIZE, // Row 1 = index 0
                    OBJECT_TILE_SIZE,
                    OBJECT_TILE_SIZE);

            Gdx.app.log("HUD", "Successfully loaded full and empty heart frames");

        } catch (Exception e) {
            Gdx.app.error("HUD", "Failed to load objects.png: " + e.getMessage());
            heartFrames = null;
        }
    }

    /**
     * Renders the HUD.
     * 
     * @param batch  SpriteBatch to draw with
     * @param player The player to display stats for
     * @param maze   The maze for exit direction calculation
     */
    public void render(SpriteBatch batch, Player player, Maze maze) {
        render(batch, player, maze, false);
    }

    /**
     * Renders the HUD.
     * 
     * @param batch        SpriteBatch to draw with
     * @param player       The player to display stats for
     * @param maze         The maze for exit direction calculation
     * @param doorUnlocked Whether the exit door is unlocked (by lever)
     */
    public void render(SpriteBatch batch, Player player, Maze maze, boolean doorUnlocked) {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        float x = padding;
        float y = camera.viewportHeight - padding;

        // Draw lives
        drawLives(batch, player, x, y);

        // Draw exit arrow (bottom right)
        drawExitArrow(batch, player, maze, doorUnlocked);

        // Draw score (top right)
        drawScore(batch, player);

        // Draw power-up status
        drawPowerUpStatus(batch, player);

        batch.end();

        // Draw sprint bar (uses shape renderer, so outside batch)
        drawSprintBar(player);
    }

    /**
     * Draws the lives display using heart icons.
     * Shows filled hearts for current lives and empty/gray hearts for lost lives.
     * Uses heart frames from objects.png row 1, columns 4-9.
     */
    private void drawLives(SpriteBatch batch, Player player, float x, float y) {
        String livesText = "Lives: ";

        // Draw shadow
        font.setColor(shadowColor);
        font.draw(batch, livesText, x + 2, y - 2);

        // Draw text
        font.setColor(heartColor);
        font.draw(batch, livesText, x, y);

        layout.setText(font, livesText);
        float textWidth = layout.width;

        int currentLives = player.getLives();
        int maxLives = player.getMaxLives();

        if (heartFrames != null && heartFrames.length == 2) {
            for (int i = 0; i < maxLives; i++) {
                TextureRegion heartToDraw;
                if (i < currentLives) {
                    heartToDraw = heartFrames[0]; // Full heart
                } else {
                    heartToDraw = heartFrames[1]; // Empty heart
                }

                if (heartToDraw != null) {
                    float heartX = x + textWidth + i * (iconSize + 5);
                    float heartY = y - iconSize + 5;
                    batch.draw(heartToDraw, heartX, heartY, iconSize, iconSize);
                }
            }
        }

        font.setColor(textColor);
    }

    /**
     * Draws the exit direction arrow.
     * 
     * @param doorUnlocked Whether the exit door is unlocked (by lever)
     */
    private void drawExitArrow(SpriteBatch batch, Player player, Maze maze, boolean doorUnlocked) {
        if (maze == null)
            return;

        float angle = maze.getAngleToClosestExit(
                player.getPosition().x + player.getWidth() / 2f,
                player.getPosition().y + player.getHeight() / 2f);

        // Position in bottom right
        float arrowX = camera.viewportWidth - padding - 50;
        float arrowY = padding + 50;

        // Draw "Exit" label - shows exit status based on lever state
        String exitLabel = doorUnlocked ? "EXIT →" : "Find Lever!";
        layout.setText(font, exitLabel);

        font.setColor(shadowColor);
        font.draw(batch, exitLabel, arrowX - layout.width / 2 + 2, arrowY + 40 - 2);

        font.setColor(doorUnlocked ? arrowColor : Color.GRAY);
        font.draw(batch, exitLabel, arrowX - layout.width / 2, arrowY + 40);

        batch.end();

        // Draw arrow using shape renderer
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        if (doorUnlocked) {
            shapeRenderer.setColor(arrowColor);
        } else {
            shapeRenderer.setColor(Color.GRAY);
        }

        // Draw arrow pointing towards exit
        drawArrow(shapeRenderer, arrowX, arrowY, angle, 30f);

        shapeRenderer.end();

        batch.begin();
        font.setColor(textColor);
    }

    /**
     * Draws an arrow shape.
     */
    private void drawArrow(ShapeRenderer sr, float x, float y, float angle, float size) {
        float rad = (float) Math.toRadians(angle);

        // Arrow tip
        float tipX = x + (float) Math.cos(rad) * size;
        float tipY = y + (float) Math.sin(rad) * size;

        // Arrow base points
        float baseAngle1 = rad + (float) Math.toRadians(140);
        float baseAngle2 = rad - (float) Math.toRadians(140);

        float base1X = tipX + (float) Math.cos(baseAngle1) * size * 0.6f;
        float base1Y = tipY + (float) Math.sin(baseAngle1) * size * 0.6f;
        float base2X = tipX + (float) Math.cos(baseAngle2) * size * 0.6f;
        float base2Y = tipY + (float) Math.sin(baseAngle2) * size * 0.6f;

        sr.triangle(tipX, tipY, base1X, base1Y, base2X, base2Y);

        // Arrow stem
        float stemLength = size * 0.5f;
        float stemWidth = size * 0.15f;
        float backX = x - (float) Math.cos(rad) * stemLength * 0.5f;
        float backY = y - (float) Math.sin(rad) * stemLength * 0.5f;

        sr.rectLine(backX, backY, x, y, stemWidth);
    }

    /**
     * Draws the score display.
     * Positioned at top-center to avoid overlap with minimap.
     */
    private void drawScore(SpriteBatch batch, Player player) {
        String scoreText = "Score: " + player.getScore();
        layout.setText(font, scoreText);

        // Center the score horizontally
        float x = (camera.viewportWidth - layout.width) / 2;
        float y = camera.viewportHeight - padding;

        // Shadow
        font.setColor(shadowColor);
        font.draw(batch, scoreText, x + 2, y - 2);

        // Text
        font.setColor(textColor);
        font.draw(batch, scoreText, x, y);
    }

    /**
     * Draws power-up status indicators.
     */
    private void drawPowerUpStatus(SpriteBatch batch, Player player) {
        float x = padding;
        float y = padding + 60;

        if (player.hasShield()) {
            font.setColor(new Color(0.5f, 0.8f, 1f, 1f));
            String shieldText = "SHIELD: " + String.format("%.1f", player.getShieldTimeRemaining()) + "s";
            font.draw(batch, shieldText, x, y);
            y += 25;
        }

        if (player.hasSpeedBoost()) {
            font.setColor(new Color(1f, 1f, 0.5f, 1f));
            String speedText = "SPEED: " + String.format("%.1f", player.getSpeedBoostTimeRemaining()) + "s";
            font.draw(batch, speedText, x, y);
        }

        font.setColor(textColor);
    }

    /**
     * Draws the sprint ability bar below the lives display.
     * Shows remaining sprint time as a blue bar that depletes over 30 seconds.
     */
    private void drawSprintBar(Player player) {
        float sprintTime = player.getSprintTimeRemaining();

        // Only show if player has sprint time
        if (sprintTime <= 0) return;

        float maxSprintTime = player.getMaxSprintDuration();
        float percentage = Math.min(sprintTime / maxSprintTime, 1f);

        // Bar dimensions and position
        float barWidth = 150f;
        float barHeight = 12f;
        float barX = padding;
        float barY = camera.viewportHeight - padding - iconSize - 20; // Below lives display

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Draw background
        shapeRenderer.setColor(sprintBarBgColor);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);

        // Draw filled portion (blue)
        shapeRenderer.setColor(sprintBarColor);
        shapeRenderer.rect(barX, barY, barWidth * percentage, barHeight);

        shapeRenderer.end();

        // Draw border
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);
        shapeRenderer.end();
    }

    /**
     * Handles screen resize.
     * 
     * @param width  New screen width
     * @param height New screen height
     */
    public void resize(int width, int height) {
        camera.setToOrtho(false, width, height);
        camera.update();
    }

    /**
     * Sets the heart icon textures array.
     * 
     * @param textures Array of heart texture regions (full to empty)
     */
    public void setHeartFrames(TextureRegion[] textures) {
        this.heartFrames = textures;
    }

    /**
     * Sets the arrow icon texture.
     * 
     * @param texture Arrow texture region
     */
    public void setArrowIcon(TextureRegion texture) {
        this.arrowIcon = texture;
    }

    /**
     * Disposes of HUD resources.
     */
    public void dispose() {
        shapeRenderer.dispose();
        if (objectsTexture != null) {
            objectsTexture.dispose();
        }
    }
}
