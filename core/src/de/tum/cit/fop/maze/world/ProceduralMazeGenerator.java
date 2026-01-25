package de.tum.cit.fop.maze.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Stack;

/**
 * Procedural maze generator for endless/survival mode.
 * Uses randomized depth-first search algorithm with seed support.
 * Difficulty parameters affect maze complexity and entity placement.
 */
@SuppressWarnings("unused")
public class ProceduralMazeGenerator {

    private final long seed;
    private final Random random;

    // Generation parameters
    private int width;
    private int height;
    private float wallDensity; // 0-1, affects additional walls
    private float trapDensity; // 0-1, affects trap placement
    private int enemyCount;
    private int keyCount;
    private int powerUpCount;
    private int heartCount;

    /**
     * Creates a generator with a specific seed.
     * 
     * @param seed The random seed for reproducible mazes
     */
    public ProceduralMazeGenerator(long seed) {
        this.seed = seed;
        this.random = new Random(seed);

        // Default parameters
        this.width = 15;
        this.height = 15;
        this.wallDensity = 0.3f;
        this.trapDensity = 0.1f;
        this.enemyCount = 3;
        this.keyCount = 1;
        this.powerUpCount = 2;
        this.heartCount = 1;
    }

    /**
     * Creates a generator with a random seed.
     */
    public ProceduralMazeGenerator() {
        this(System.currentTimeMillis());
    }

    /**
     * Configures the generator based on difficulty.
     * 
     * @param difficultyManager The difficulty manager
     * @return this for chaining
     */
    public ProceduralMazeGenerator withDifficulty(DifficultyManager difficultyManager) {
        this.width = difficultyManager.getRecommendedMazeSize();
        this.height = this.width;
        this.trapDensity = 0.05f + (difficultyManager.getTrapDensityMultiplier() - 1f) * 0.1f;
        this.enemyCount = difficultyManager.getRecommendedEnemyCount(width);
        this.keyCount = Math.max(1, difficultyManager.getWavesCompleted() / 5 + 1);
        this.powerUpCount = (int) (3 * difficultyManager.getPowerUpFrequencyMultiplier());
        return this;
    }

    /**
     * Sets maze dimensions.
     * 
     * @param width  Maze width in tiles
     * @param height Maze height in tiles
     * @return this for chaining
     */
    public ProceduralMazeGenerator withSize(int width, int height) {
        this.width = width;
        this.height = height;
        return this;
    }

    /**
     * Sets enemy count.
     * 
     * @param count Number of enemies
     * @return this for chaining
     */
    public ProceduralMazeGenerator withEnemies(int count) {
        this.enemyCount = count;
        return this;
    }

    /**
     * Sets trap density.
     * 
     * @param density Trap density (0-1)
     * @return this for chaining
     */
    public ProceduralMazeGenerator withTrapDensity(float density) {
        this.trapDensity = MathUtils.clamp(density, 0f, 1f);
        return this;
    }

    /**
     * Generates a maze.
     *
     * @return The generated Maze object
     */
    public Maze generate() {
        // Maximum attempts to generate a valid maze
        int maxAttempts = 10;

        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            TileType[][] grid = new TileType[height][width];

            // Initialize with walls
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    grid[y][x] = TileType.WALL;
                }
            }

            // Generate maze paths using DFS
            generatePaths(grid);

            // Place entry point
            Vector2 entry = placeEntry(grid);

            // Place exit(s) on border
            List<Vector2> exits = placeExits(grid, entry);

            // Verify connectivity between entry and exit
            if (!exits.isEmpty() && isConnected(grid, entry, exits.get(0))) {
                // Place keys (levers)
                placeKeys(grid, entry, exits);

                // Place traps
                placeTraps(grid, entry);

                // Place enemies
                placeEnemies(grid, entry);

                // Place power-ups
                placePowerUps(grid, entry);

                // Place hearts
                placeHearts(grid, entry);

                return new Maze(grid);
            }

            // Reset random with modified seed for next attempt
            random.setSeed(seed + attempt + 1);
        }

        // Fallback: generate a simple valid maze
        return generateFallbackMaze();
    }

    /**
     * Checks if two positions are connected using flood fill.
     */
    private boolean isConnected(TileType[][] grid, Vector2 start, Vector2 end) {
        boolean[][] visited = new boolean[height][width];
        Stack<int[]> stack = new Stack<>();
        stack.push(new int[] { (int) start.x, (int) start.y });

        int endX = (int) end.x;
        int endY = (int) end.y;

        while (!stack.isEmpty()) {
            int[] current = stack.pop();
            int x = current[0];
            int y = current[1];

            if (x == endX && y == endY) {
                return true;
            }

            if (x < 0 || x >= width || y < 0 || y >= height) {
                continue;
            }

            if (visited[y][x]) {
                continue;
            }

            TileType tile = grid[y][x];
            if (tile == TileType.WALL) {
                continue;
            }

            visited[y][x] = true;

            // Add neighbors
            stack.push(new int[] { x + 1, y });
            stack.push(new int[] { x - 1, y });
            stack.push(new int[] { x, y + 1 });
            stack.push(new int[] { x, y - 1 });
        }

        return false;
    }

    /**
     * Generates a simple fallback maze guaranteed to be completable.
     */
    private Maze generateFallbackMaze() {
        TileType[][] grid = new TileType[height][width];

        // Initialize with walls
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                grid[y][x] = TileType.WALL;
            }
        }

        // Create a simple corridor from entry to exit
        // Entry at (1, 1)
        grid[1][1] = TileType.ENTRY;

        // Create path along edges
        for (int x = 1; x < width - 1; x++) {
            grid[1][x] = TileType.FLOOR;
        }
        for (int y = 1; y < height - 1; y++) {
            grid[y][width - 2] = TileType.FLOOR;
        }

        // Exit on right border
        grid[height - 2][width - 1] = TileType.EXIT;
        grid[height - 2][width - 2] = TileType.FLOOR; // Connect to path

        // Place a key
        grid[1][width / 2] = TileType.KEY;

        return new Maze(grid);
    }

    /**
     * Generates maze paths using randomized DFS.
     */
    private void generatePaths(TileType[][] grid) {
        // Start from a random odd position (ensures walls between paths)
        int startX = 1 + random.nextInt((width - 2) / 2) * 2;
        int startY = 1 + random.nextInt((height - 2) / 2) * 2;

        // Ensure start is odd
        if (startX % 2 == 0)
            startX++;
        if (startY % 2 == 0)
            startY++;

        Stack<int[]> stack = new Stack<>();
        stack.push(new int[] { startX, startY });
        grid[startY][startX] = TileType.FLOOR;

        // Direction offsets (x, y) - moving 2 cells at a time
        int[][] directions = { { 0, 2 }, { 2, 0 }, { 0, -2 }, { -2, 0 } };

        while (!stack.isEmpty()) {
            int[] current = stack.peek();
            int cx = current[0];
            int cy = current[1];

            // Find unvisited neighbors
            List<int[]> neighbors = new ArrayList<>();
            for (int[] dir : directions) {
                int nx = cx + dir[0];
                int ny = cy + dir[1];

                if (nx > 0 && nx < width - 1 && ny > 0 && ny < height - 1) {
                    if (grid[ny][nx] == TileType.WALL) {
                        neighbors.add(new int[] { nx, ny, dir[0] / 2, dir[1] / 2 });
                    }
                }
            }

            if (!neighbors.isEmpty()) {
                // Choose random neighbor
                int[] chosen = neighbors.get(random.nextInt(neighbors.size()));
                int nx = chosen[0];
                int ny = chosen[1];
                int dx = chosen[2];
                int dy = chosen[3];

                // Carve path
                grid[cy + dy][cx + dx] = TileType.FLOOR;
                grid[ny][nx] = TileType.FLOOR;

                stack.push(new int[] { nx, ny });
            } else {
                stack.pop();
            }
        }

        // Add some random passages for variety (removes dead ends)
        int extraPassages = (int) (width * height * 0.02f);
        for (int i = 0; i < extraPassages; i++) {
            int x = 1 + random.nextInt(width - 2);
            int y = 1 + random.nextInt(height - 2);

            if (grid[y][x] == TileType.WALL) {
                // Check if carving here creates a valid passage
                int floorNeighbors = 0;
                if (y > 0 && grid[y - 1][x] == TileType.FLOOR)
                    floorNeighbors++;
                if (y < height - 1 && grid[y + 1][x] == TileType.FLOOR)
                    floorNeighbors++;
                if (x > 0 && grid[y][x - 1] == TileType.FLOOR)
                    floorNeighbors++;
                if (x < width - 1 && grid[y][x + 1] == TileType.FLOOR)
                    floorNeighbors++;

                if (floorNeighbors >= 2) {
                    grid[y][x] = TileType.FLOOR;
                }
            }
        }
    }

    /**
     * Places the entry point.
     */
    private Vector2 placeEntry(TileType[][] grid) {
        // Place entry near top-left
        for (int y = 1; y < height / 3; y++) {
            for (int x = 1; x < width / 3; x++) {
                if (grid[y][x] == TileType.FLOOR) {
                    grid[y][x] = TileType.ENTRY;
                    return new Vector2(x, y);
                }
            }
        }
        // Fallback
        grid[1][1] = TileType.ENTRY;
        return new Vector2(1, 1);
    }

    /**
     * Places exit point(s) on the maze border.
     */
    private List<Vector2> placeExits(TileType[][] grid, Vector2 entry) {
        List<Vector2> exits = new ArrayList<>();
        List<int[]> borderCandidates = new ArrayList<>();

        // Collect floor tiles adjacent to borders that can become exits
        // Bottom border (y = 0) - check if (x, 1) is floor
        for (int x = 1; x < width - 1; x++) {
            if (grid[1][x] == TileType.FLOOR) {
                borderCandidates.add(new int[] { x, 0 });
            }
        }
        // Top border (y = height-1) - check if (x, height-2) is floor
        for (int x = 1; x < width - 1; x++) {
            if (grid[height - 2][x] == TileType.FLOOR) {
                borderCandidates.add(new int[] { x, height - 1 });
            }
        }
        // Left border (x = 0) - check if (1, y) is floor
        for (int y = 1; y < height - 1; y++) {
            if (grid[y][1] == TileType.FLOOR) {
                borderCandidates.add(new int[] { 0, y });
            }
        }
        // Right border (x = width-1) - check if (width-2, y) is floor
        for (int y = 1; y < height - 1; y++) {
            if (grid[y][width - 2] == TileType.FLOOR) {
                borderCandidates.add(new int[] { width - 1, y });
            }
        }

        if (borderCandidates.isEmpty()) {
            // No valid border positions, create one
            // Force an exit on right border by carving a path
            int exitY = height / 2;
            grid[exitY][width - 2] = TileType.FLOOR;
            grid[exitY][width - 1] = TileType.EXIT;
            exits.add(new Vector2(width - 1, exitY));
            return exits;
        }

        // Find the border position farthest from entry
        float maxDist = 0;
        int[] bestCandidate = borderCandidates.get(0);

        for (int[] candidate : borderCandidates) {
            float dist = Vector2.dst(entry.x, entry.y, candidate[0], candidate[1]);
            if (dist > maxDist) {
                maxDist = dist;
                bestCandidate = candidate;
            }
        }

        int exitX = bestCandidate[0];
        int exitY = bestCandidate[1];

        grid[exitY][exitX] = TileType.EXIT;
        exits.add(new Vector2(exitX, exitY));

        return exits;
    }

    /**
     * Places key/lever positions.
     */
    private void placeKeys(TileType[][] grid, Vector2 entry, List<Vector2> exits) {
        List<Vector2> candidates = getFloorPositions(grid, entry, exits);

        // Place keys away from entry but not at exit
        for (int i = 0; i < keyCount && !candidates.isEmpty(); i++) {
            // Prefer positions far from entry
            candidates.sort((a, b) -> Float.compare(
                    Vector2.dst(entry.x, entry.y, b.x, b.y),
                    Vector2.dst(entry.x, entry.y, a.x, a.y)));

            // Pick from top third of candidates
            int index = random.nextInt(Math.max(1, candidates.size() / 3));
            Vector2 pos = candidates.remove(index);
            grid[(int) pos.y][(int) pos.x] = TileType.KEY;
        }
    }

    /**
     * Places traps.
     */
    private void placeTraps(TileType[][] grid, Vector2 entry) {
        List<Vector2> candidates = getFloorPositions(grid, entry, new ArrayList<>());
        int trapCount = (int) (candidates.size() * trapDensity);

        for (int i = 0; i < trapCount && !candidates.isEmpty(); i++) {
            int index = random.nextInt(candidates.size());
            Vector2 pos = candidates.remove(index);

            // Don't place adjacent to entry
            if (Vector2.dst(entry.x, entry.y, pos.x, pos.y) > 3) {
                grid[(int) pos.y][(int) pos.x] = TileType.TRAP;
            }
        }
    }

    /**
     * Places enemy spawn points.
     */
    private void placeEnemies(TileType[][] grid, Vector2 entry) {
        List<Vector2> candidates = getFloorPositions(grid, entry, new ArrayList<>());

        for (int i = 0; i < enemyCount && !candidates.isEmpty(); i++) {
            // Place enemies away from entry
            candidates.sort((a, b) -> Float.compare(
                    Vector2.dst(entry.x, entry.y, b.x, b.y),
                    Vector2.dst(entry.x, entry.y, a.x, a.y)));

            int index = random.nextInt(Math.max(1, candidates.size() / 2));
            Vector2 pos = candidates.remove(index);

            if (Vector2.dst(entry.x, entry.y, pos.x, pos.y) > 5) {
                grid[(int) pos.y][(int) pos.x] = TileType.ENEMY;
            }
        }
    }

    /**
     * Places power-ups.
     */
    private void placePowerUps(TileType[][] grid, Vector2 entry) {
        List<Vector2> candidates = getFloorPositions(grid, entry, new ArrayList<>());

        for (int i = 0; i < powerUpCount && !candidates.isEmpty(); i++) {
            int index = random.nextInt(candidates.size());
            Vector2 pos = candidates.remove(index);

            // Alternate between speed and shield
            TileType type = (i % 2 == 0) ? TileType.SPEED_POWERUP : TileType.SHIELD_POWERUP;
            grid[(int) pos.y][(int) pos.x] = type;
        }
    }

    /**
     * Places heart pickups.
     */
    private void placeHearts(TileType[][] grid, Vector2 entry) {
        List<Vector2> candidates = getFloorPositions(grid, entry, new ArrayList<>());

        for (int i = 0; i < heartCount && !candidates.isEmpty(); i++) {
            int index = random.nextInt(candidates.size());
            Vector2 pos = candidates.remove(index);
            grid[(int) pos.y][(int) pos.x] = TileType.HEART;
        }
    }

    /**
     * Gets all floor positions excluding entry and exits.
     */
    private List<Vector2> getFloorPositions(TileType[][] grid, Vector2 entry, List<Vector2> exits) {
        List<Vector2> positions = new ArrayList<>();

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                if (grid[y][x] == TileType.FLOOR) {
                    Vector2 pos = new Vector2(x, y);
                    if (!pos.equals(entry) && !exits.contains(pos)) {
                        positions.add(pos);
                    }
                }
            }
        }

        return positions;
    }

    /**
     * Gets the seed used for generation.
     * 
     * @return The seed
     */
    public long getSeed() {
        return seed;
    }

    /**
     * Gets the configured width.
     * 
     * @return Maze width
     */
    public int getWidth() {
        return width;
    }

    /**
     * Gets the configured height.
     * 
     * @return Maze height
     */
    public int getHeight() {
        return height;
    }
}
