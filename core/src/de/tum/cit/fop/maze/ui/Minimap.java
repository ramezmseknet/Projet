package de.tum.cit.fop.maze.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Vector2;
import de.tum.cit.fop.maze.entity.Player;
import de.tum.cit.fop.maze.world.Maze;
import de.tum.cit.fop.maze.world.TileType;

/**
 * Renders a minimap showing the maze layout and player position.
 */
public class Minimap {

    private static final int DEFAULT_SIZE = 150;
    private static final int MARGIN = 10;
    private static final float CELL_MIN_SIZE = 2f;

    private ShapeRenderer shapeRenderer;
    private OrthographicCamera camera;
    private int mapSize;
    private int screenX, screenY;
    private float cellSize;
    private float alpha;
    private boolean visible;

    // Colors
    private Color wallColor;
    private Color floorColor;
    private Color playerColor;
    private Color exitColor;
    private Color keyColor;
    private Color enemyColor;
    private Color backgroundColor;

    // FOW (Fog of War)
    private boolean fogOfWar;
    private boolean[][] explored;
    private int exploredRadius;

    public Minimap() {
        this(DEFAULT_SIZE);
    }

    public Minimap(int size) {
        shapeRenderer = new ShapeRenderer();
        camera = new OrthographicCamera();
        camera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.update();
        this.mapSize = size;
        this.alpha = 0.8f;
        this.visible = true;
        this.fogOfWar = false;
        this.exploredRadius = 3;

        // Default colors
        wallColor = new Color(0.3f, 0.3f, 0.3f, alpha);
        floorColor = new Color(0.15f, 0.15f, 0.2f, alpha);
        playerColor = new Color(0.2f, 0.8f, 0.2f, alpha);
        exitColor = new Color(0.2f, 0.6f, 1f, alpha);
        keyColor = new Color(1f, 0.8f, 0.2f, alpha);
        enemyColor = new Color(0.9f, 0.2f, 0.2f, alpha);
        backgroundColor = new Color(0f, 0f, 0f, alpha * 0.5f);

        // Default position: top-right corner
        updatePosition();
    }

    /**
     * Updates minimap screen position based on screen size.
     */
    private void updatePosition() {
        screenX = Gdx.graphics.getWidth() - mapSize - MARGIN;
        screenY = Gdx.graphics.getHeight() - mapSize - MARGIN;
    }

    /**
     * Sets whether fog of war is enabled.
     */
    public void setFogOfWar(boolean enabled) {
        this.fogOfWar = enabled;
    }

    /**
     * Initializes fog of war grid for a maze.
     */
    public void initFogOfWar(Maze maze) {
        explored = new boolean[maze.getWidth()][maze.getHeight()];
        fogOfWar = true;
    }

    /**
     * Updates exploration based on player position.
     */
    public void updateExploration(Player player) {
        if (!fogOfWar || explored == null)
            return;

        int px = player.getTileX();
        int py = player.getTileY();

        for (int dx = -exploredRadius; dx <= exploredRadius; dx++) {
            for (int dy = -exploredRadius; dy <= exploredRadius; dy++) {
                int x = px + dx;
                int y = py + dy;
                if (x >= 0 && x < explored.length && y >= 0 && y < explored[0].length) {
                    explored[x][y] = true;
                }
            }
        }
    }

    /**
     * Renders the minimap.
     * 
     * @param maze           The maze to display
     * @param player         The player
     * @param enemyPositions Optional array of enemy positions (can be null)
     */
    public void render(Maze maze, Player player, Vector2[] enemyPositions) {
        if (!visible)
            return;

        // Calculate cell size based on maze dimensions
        int mazeWidth = maze.getWidth();
        int mazeHeight = maze.getHeight();
        cellSize = Math.max(CELL_MIN_SIZE, (float) mapSize / Math.max(mazeWidth, mazeHeight));

        // Actual minimap size
        float actualWidth = mazeWidth * cellSize;
        float actualHeight = mazeHeight * cellSize;

        // Update position using camera viewport for consistent coordinates
        screenX = (int) camera.viewportWidth - (int) actualWidth - MARGIN;
        screenY = (int) camera.viewportHeight - (int) actualHeight - MARGIN;

        // Enable blending
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Set projection matrix to ensure correct screen-space rendering
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Background
        shapeRenderer.setColor(backgroundColor);
        shapeRenderer.rect(screenX - 2, screenY - 2, actualWidth + 4, actualHeight + 4);

        // Render maze tiles
        for (int x = 0; x < mazeWidth; x++) {
            for (int y = 0; y < mazeHeight; y++) {
                if (fogOfWar && explored != null && !explored[x][y]) {
                    continue; // Skip unexplored tiles
                }

                TileType tile = maze.getTileAt(x, y);
                Color tileColor = getTileColor(tile);

                shapeRenderer.setColor(tileColor);
                shapeRenderer.rect(
                        screenX + x * cellSize,
                        screenY + y * cellSize,
                        cellSize - 0.5f,
                        cellSize - 0.5f);
            }
        }

        // Render keys
        shapeRenderer.setColor(keyColor);
        for (Vector2 keyPos : maze.getKeyPositions()) {
            if (!fogOfWar || (explored != null && explored[(int) keyPos.x][(int) keyPos.y])) {
                shapeRenderer.rect(
                        screenX + keyPos.x * cellSize + cellSize * 0.25f,
                        screenY + keyPos.y * cellSize + cellSize * 0.25f,
                        cellSize * 0.5f,
                        cellSize * 0.5f);
            }
        }

        // Render enemies
        if (enemyPositions != null) {
            shapeRenderer.setColor(enemyColor);
            for (Vector2 enemyPos : enemyPositions) {
                int ex = (int) (enemyPos.x / 16); // Convert world to tile coords
                int ey = (int) (enemyPos.y / 16);
                if (!fogOfWar
                        || (explored != null && ex < explored.length && ey < explored[0].length && explored[ex][ey])) {
                    shapeRenderer.circle(
                            screenX + ex * cellSize + cellSize / 2f,
                            screenY + ey * cellSize + cellSize / 2f,
                            cellSize * 0.4f);
                }
            }
        }

        // Render exit
        Vector2 exit = maze.findClosestExit(0, 0);
        if (exit != null) {
            shapeRenderer.setColor(exitColor);
            shapeRenderer.rect(
                    screenX + exit.x * cellSize,
                    screenY + exit.y * cellSize,
                    cellSize,
                    cellSize);
        }

        // Render player
        shapeRenderer.setColor(playerColor);
        shapeRenderer.circle(
                screenX + player.getTileX() * cellSize + cellSize / 2f,
                screenY + player.getTileY() * cellSize + cellSize / 2f,
                cellSize * 0.6f);

        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    /**
     * Gets the color for a tile type.
     */
    private Color getTileColor(TileType tile) {
        if (tile == null)
            return floorColor;

        switch (tile) {
            case WALL:
                return wallColor;
            case EXIT:
                return exitColor;
            case KEY:
                return keyColor;
            default:
                return floorColor;
        }
    }

    /**
     * Toggles minimap visibility.
     */
    public void toggle() {
        visible = !visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
        // Update all colors with new alpha
        wallColor.a = alpha;
        floorColor.a = alpha;
        playerColor.a = alpha;
        exitColor.a = alpha;
        keyColor.a = alpha;
        enemyColor.a = alpha;
        backgroundColor.a = alpha * 0.5f;
    }

    public void resize(int width, int height) {
        camera.setToOrtho(false, width, height);
        camera.update();
        updatePosition();
    }

    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }
}
