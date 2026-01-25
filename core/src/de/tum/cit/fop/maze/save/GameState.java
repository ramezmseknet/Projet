package de.tum.cit.fop.maze.save;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents the complete game state for saving/loading.
 */
public class GameState {
    
    // Level info
    public String levelFile;
    
    // Player state
    public float playerX;
    public float playerY;
    public int lives;
    public float stateTime;
    
    // Collected items
    public Set<String> collectedKeys = new HashSet<>();
    
    // Game progress
    public long playTime; // in milliseconds
    public int score;
    
    // Metadata
    public long saveTime;
    public String saveName;
    
    public GameState() {
        // Default constructor for JSON
        saveTime = System.currentTimeMillis();
    }
    
    /**
     * Creates a game state with basic info.
     */
    public GameState(String levelFile, float playerX, float playerY, int lives) {
        this();
        this.levelFile = levelFile;
        this.playerX = playerX;
        this.playerY = playerY;
        this.lives = lives;
    }
    
    /**
     * Adds a collected key ID.
     */
    public void addCollectedKey(String keyId) {
        collectedKeys.add(keyId);
    }
    
    /**
     * Checks if a key was collected.
     */
    public boolean hasKey(String keyId) {
        return collectedKeys.contains(keyId);
    }
}
