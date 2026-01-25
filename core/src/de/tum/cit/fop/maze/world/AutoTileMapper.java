package de.tum.cit.fop.maze.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Handles autotiling for wall tiles based on their position in the map.
 * - Border walls (outer perimeter) use corner/edge tiles from tiles.json
 * - Interior walls use the tile at col:3, row:0
 * Loads tiles from CastleTiles.png tileset.
 */
public class AutoTileMapper {

    // CastleTiles.png tileset configuration
    private static final String TILESET_PATH = "backgrounds/CastleTiles.png";
    private static final int TILE_SIZE = 32;

    private Texture tilesetTexture;

    // Border wall tiles (from tiles.json - rows 4-6, cols 0-2)
    private TextureRegion cornerTopLeft;
    private TextureRegion edgeTop;
    private TextureRegion cornerTopRight;
    private TextureRegion edgeLeft;
    private TextureRegion edgeRight;
    private TextureRegion cornerBottomLeft;
    private TextureRegion edgeBottom;
    private TextureRegion cornerBottomRight;

    // Interior wall tile (col: 3, row: 0)
    private TextureRegion interiorWall;

    // Floor tile (col: 1, row: 1)
    private TextureRegion floorTile;

    public AutoTileMapper() {
        loadTileTextures();
    }

    private void loadTileTextures() {
        // Load the CastleTiles.png tileset
        tilesetTexture = new Texture(Gdx.files.internal(TILESET_PATH));

        // Border wall tiles from tiles.json mapping (rows 4-6, cols 0-2)
        cornerTopLeft = getTileAt(0, 3);      // col 0, row 3 - top-left corner
        edgeTop = getTileAt(1, 3);            // col 1, row 3 - top edge
        cornerTopRight = getTileAt(2, 3);     // col 2, row 3 - top-right corner
        edgeLeft = getTileAt(0, 4);           // col 0, row 4 - left edge
        edgeRight = getTileAt(2, 4);          // col 2, row 4 - right edge
        cornerBottomLeft = getTileAt(0, 5);   // col 0, row 5 - bottom-left corner
        edgeBottom = getTileAt(1, 5);         // col 1, row 5 - bottom edge
        cornerBottomRight = getTileAt(2, 5);  // col 2, row 5 - bottom-right corner

        // Interior wall tile at col 3, row 0
        interiorWall = getTileAt(3, 0);

        // Floor tile at col 1, row 1
        floorTile = getTileAt(1, 1);
    }

    /**
     * Gets a tile region from the tileset at the specified grid position.
     * @param col Column index (0-based)
     * @param row Row index (0-based)
     * @return TextureRegion for the tile
     */
    private TextureRegion getTileAt(int col, int row) {
        return new TextureRegion(tilesetTexture,
            col * TILE_SIZE,
            row * TILE_SIZE,
            TILE_SIZE,
            TILE_SIZE);
    }

    /**
     * Gets the appropriate wall texture for a border wall based on its position.
     * @param x Tile X coordinate
     * @param y Tile Y coordinate
     * @param mapWidth Total map width in tiles
     * @param mapHeight Total map height in tiles
     * @return The appropriate border wall texture
     */
    public TextureRegion getBorderWallTile(int x, int y, int mapWidth, int mapHeight) {
        boolean isTop = (y == mapHeight - 1);
        boolean isBottom = (y == 0);
        boolean isLeft = (x == 0);
        boolean isRight = (x == mapWidth - 1);

        // Corners
        if (isTop && isLeft) return cornerTopLeft;
        if (isTop && isRight) return cornerTopRight;
        if (isBottom && isLeft) return cornerBottomLeft;
        if (isBottom && isRight) return cornerBottomRight;

        // Edges
        if (isTop) return edgeTop;
        if (isBottom) return edgeBottom;
        if (isLeft) return edgeLeft;
        if (isRight) return edgeRight;

        // Fallback (shouldn't happen for border walls)
        return interiorWall;
    }

    /**
     * Gets the interior wall tile (col 3, row 0).
     * Used for walls that are not on the map border.
     */
    public TextureRegion getInteriorWallTile() {
        return interiorWall;
    }

    /**
     * Gets the floor tile (col 1, row 1).
     * Used for walkable floor areas.
     */
    public TextureRegion getFloorTile() {
        return floorTile;
    }

    /**
     * Checks if a position is on the map border.
     * @param x Tile X coordinate
     * @param y Tile Y coordinate
     * @param mapWidth Total map width in tiles
     * @param mapHeight Total map height in tiles
     * @return true if the position is on the border
     */
    public boolean isBorderPosition(int x, int y, int mapWidth, int mapHeight) {
        return x == 0 || y == 0 || x == mapWidth - 1 || y == mapHeight - 1;
    }

    /**
     * Disposes all loaded textures.
     */
    public void dispose() {
        if (tilesetTexture != null) {
            tilesetTexture.dispose();
        }
    }
}
