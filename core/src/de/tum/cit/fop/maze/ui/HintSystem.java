package de.tum.cit.fop.maze.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

import java.util.*;

/**
 * Provides contextual hints based on player situation.
 * Shows tips when player struggles or does something new.
 */
public class HintSystem {
    
    /**
     * Hint categories for organization.
     */
    public enum HintCategory {
        MOVEMENT,
        COMBAT,
        COLLECTIBLES,
        POWERUPS,
        STRATEGY,
        TIPS
    }
    
    /**
     * Condition for showing a hint.
     */
    public enum HintTrigger {
        IDLE_TOO_LONG,          // Player hasn't moved for X seconds
        REPEATED_DEATHS,        // Died multiple times in same area
        LOW_HEALTH,             // Health below threshold
        NEAR_ENEMY,             // Enemy is close
        NEAR_EXIT_NO_KEYS,      // At exit without all keys
        TIME_RUNNING_LOW,       // Level timer almost expired
        FIRST_POWERUP,          // First time seeing a power-up
        STUCK_IN_CORNER,        // Player hasn't made progress
        HIGH_SCORE_POTENTIAL,   // Could improve score
        RANDOM_TIP              // Periodic random tips
    }
    
    /**
     * A hint message with metadata.
     */
    public static class Hint {
        public final String id;
        public final String message;
        public final HintCategory category;
        public final HintTrigger trigger;
        public final int priority; // Higher = more important
        
        public Hint(String id, String message, HintCategory category, HintTrigger trigger, int priority) {
            this.id = id;
            this.message = message;
            this.category = category;
            this.trigger = trigger;
            this.priority = priority;
        }
    }
    
    // Hint database
    private Map<HintTrigger, List<Hint>> hintsByTrigger;
    private Set<String> shownHintIds;
    private List<String> randomTips;
    
    // Display state
    private Hint currentHint;
    private float displayTimer;
    private float displayDuration;
    private float fadeProgress;
    private boolean isShowing;
    
    // Trigger tracking
    private float idleTimer;
    private int deathsInArea;
    private int lastDeathTileX, lastDeathTileY;
    private float randomTipTimer;
    private float randomTipInterval;
    
    // Settings
    private boolean hintsEnabled;
    private boolean showRandomTips;
    private int maxHintsPerSession;
    private int hintsShownThisSession;
    
    // Rendering
    private BitmapFont font;
    private ShapeRenderer shapeRenderer;
    
    public HintSystem() {
        this.hintsByTrigger = new EnumMap<>(HintTrigger.class);
        this.shownHintIds = new HashSet<>();
        this.randomTips = new ArrayList<>();
        
        this.displayDuration = 5f;
        this.fadeProgress = 0f;
        this.isShowing = false;
        
        this.idleTimer = 0f;
        this.randomTipTimer = 0f;
        this.randomTipInterval = 60f; // 1 minute between random tips
        
        this.hintsEnabled = true;
        this.showRandomTips = true;
        this.maxHintsPerSession = 20;
        this.hintsShownThisSession = 0;
        
        this.shapeRenderer = new ShapeRenderer();
        
        initializeHints();
    }
    
    /**
     * Initializes all hint messages.
     */
    private void initializeHints() {
        // Initialize trigger lists
        for (HintTrigger trigger : HintTrigger.values()) {
            hintsByTrigger.put(trigger, new ArrayList<>());
        }
        
        // Movement hints
        addHint("move_wasd", "Use WASD or Arrow Keys to move around the maze.",
                HintCategory.MOVEMENT, HintTrigger.IDLE_TOO_LONG, 10);
        addHint("move_run", "Hold SHIFT to run faster - useful for escaping enemies!",
                HintCategory.MOVEMENT, HintTrigger.NEAR_ENEMY, 8);
        
        // Combat hints
        addHint("avoid_enemies", "Enemies can't catch you if you keep moving. Don't stop in open areas!",
                HintCategory.COMBAT, HintTrigger.REPEATED_DEATHS, 9);
        addHint("use_corners", "Use corners and narrow passages to lose enemies.",
                HintCategory.COMBAT, HintTrigger.NEAR_ENEMY, 7);
        addHint("low_health", "You're low on health! Look for hearts to restore lives.",
                HintCategory.COMBAT, HintTrigger.LOW_HEALTH, 10);
        
        // Collectible hints
        addHint("collect_keys", "Collect all keys to unlock the exit door.",
                HintCategory.COLLECTIBLES, HintTrigger.NEAR_EXIT_NO_KEYS, 10);
        addHint("coins_score", "Coins increase your score - look for hidden areas!",
                HintCategory.COLLECTIBLES, HintTrigger.HIGH_SCORE_POTENTIAL, 5);
        addHint("gems_valuable", "Gems are rare but worth many points!",
                HintCategory.COLLECTIBLES, HintTrigger.RANDOM_TIP, 3);
        
        // Power-up hints
        addHint("powerup_shield", "The blue shield protects you from one enemy hit.",
                HintCategory.POWERUPS, HintTrigger.FIRST_POWERUP, 8);
        addHint("powerup_speed", "Speed boosts help you outrun enemies.",
                HintCategory.POWERUPS, HintTrigger.FIRST_POWERUP, 8);
        addHint("powerup_freeze", "Freeze power-ups stop enemies in their tracks!",
                HintCategory.POWERUPS, HintTrigger.FIRST_POWERUP, 8);
        
        // Strategy hints
        addHint("plan_route", "Plan your route before rushing in - look at the minimap!",
                HintCategory.STRATEGY, HintTrigger.REPEATED_DEATHS, 7);
        addHint("time_warning", "Time is running out! Head for the exit!",
                HintCategory.STRATEGY, HintTrigger.TIME_RUNNING_LOW, 10);
        
        // Random tips
        randomTips.add("Pro tip: The minimap shows enemy positions!");
        randomTips.add("Collecting all coins in a level unlocks bonus content.");
        randomTips.add("Try to find the fastest route through each level.");
        randomTips.add("Power-ups respawn after some time.");
        randomTips.add("Look for secret passages in the walls!");
        randomTips.add("Your score multiplier increases with consecutive pickups.");
        randomTips.add("The pause menu lets you adjust settings mid-game.");
    }
    
    private void addHint(String id, String message, HintCategory category, HintTrigger trigger, int priority) {
        Hint hint = new Hint(id, message, category, trigger, priority);
        hintsByTrigger.get(trigger).add(hint);
    }
    
    /**
     * Updates the hint system state.
     */
    public void update(float deltaTime, HintContext context) {
        if (!hintsEnabled) return;
        
        // Update display timer
        if (isShowing) {
            displayTimer += deltaTime;
            
            // Fade in
            if (displayTimer < 0.3f) {
                fadeProgress = displayTimer / 0.3f;
            }
            // Fully visible
            else if (displayTimer < displayDuration - 0.5f) {
                fadeProgress = 1f;
            }
            // Fade out
            else if (displayTimer < displayDuration) {
                fadeProgress = (displayDuration - displayTimer) / 0.5f;
            }
            // Done
            else {
                isShowing = false;
                currentHint = null;
            }
        }
        
        // Check triggers
        checkIdleTrigger(deltaTime, context);
        checkHealthTrigger(context);
        checkTimeTrigger(context);
        checkRandomTipTrigger(deltaTime);
    }
    
    private void checkIdleTrigger(float deltaTime, HintContext context) {
        if (context.playerMoving) {
            idleTimer = 0f;
        } else {
            idleTimer += deltaTime;
            if (idleTimer > 10f) { // 10 seconds idle
                triggerHint(HintTrigger.IDLE_TOO_LONG);
                idleTimer = 0f;
            }
        }
    }
    
    private void checkHealthTrigger(HintContext context) {
        if (context.playerHealthPercent < 0.3f) {
            triggerHint(HintTrigger.LOW_HEALTH);
        }
    }
    
    private void checkTimeTrigger(HintContext context) {
        if (context.hasTimeLimit && context.timeRemainingPercent < 0.2f) {
            triggerHint(HintTrigger.TIME_RUNNING_LOW);
        }
    }
    
    private void checkRandomTipTrigger(float deltaTime) {
        if (showRandomTips && !isShowing) {
            randomTipTimer += deltaTime;
            if (randomTipTimer >= randomTipInterval) {
                showRandomTip();
                randomTipTimer = 0f;
            }
        }
    }
    
    /**
     * Triggers a hint for the given condition.
     */
    public void triggerHint(HintTrigger trigger) {
        if (!hintsEnabled || isShowing || hintsShownThisSession >= maxHintsPerSession) {
            return;
        }
        
        List<Hint> candidates = hintsByTrigger.get(trigger);
        if (candidates.isEmpty()) return;
        
        // Find highest priority unshown hint
        Hint bestHint = null;
        for (Hint hint : candidates) {
            if (!shownHintIds.contains(hint.id)) {
                if (bestHint == null || hint.priority > bestHint.priority) {
                    bestHint = hint;
                }
            }
        }
        
        if (bestHint != null) {
            showHint(bestHint);
        }
    }
    
    /**
     * Shows a specific hint.
     */
    private void showHint(Hint hint) {
        currentHint = hint;
        displayTimer = 0f;
        fadeProgress = 0f;
        isShowing = true;
        shownHintIds.add(hint.id);
        hintsShownThisSession++;
    }
    
    /**
     * Shows a random gameplay tip.
     */
    private void showRandomTip() {
        if (randomTips.isEmpty()) return;
        
        String tip = randomTips.get(MathUtils.random(randomTips.size() - 1));
        Hint randomHint = new Hint("random_" + System.currentTimeMillis(), tip,
                                   HintCategory.TIPS, HintTrigger.RANDOM_TIP, 1);
        showHint(randomHint);
    }
    
    /**
     * Records a player death for tracking repeated deaths.
     */
    public void recordDeath(int tileX, int tileY) {
        if (Math.abs(tileX - lastDeathTileX) < 3 && Math.abs(tileY - lastDeathTileY) < 3) {
            deathsInArea++;
            if (deathsInArea >= 2) {
                triggerHint(HintTrigger.REPEATED_DEATHS);
                deathsInArea = 0;
            }
        } else {
            lastDeathTileX = tileX;
            lastDeathTileY = tileY;
            deathsInArea = 1;
        }
    }
    
    /**
     * Renders the current hint.
     */
    public void render(SpriteBatch batch) {
        if (!isShowing || currentHint == null || font == null) return;
        
        batch.end();
        
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        
        float boxWidth = Math.min(500f, screenWidth - 40f);
        float boxHeight = 60f;
        float boxX = (screenWidth - boxWidth) / 2f;
        float boxY = screenHeight - 100f;
        
        // Draw background
        Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0f, 0f, 0f, 0.8f * fadeProgress);
        shapeRenderer.rect(boxX, boxY, boxWidth, boxHeight);
        shapeRenderer.end();
        
        // Draw border
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.3f, 0.7f, 1f, fadeProgress);
        shapeRenderer.rect(boxX, boxY, boxWidth, boxHeight);
        shapeRenderer.end();
        
        batch.begin();
        
        // Draw text
        font.setColor(1f, 1f, 1f, fadeProgress);
        font.draw(batch, currentHint.message, 
                 boxX + 15f, boxY + boxHeight - 20f,
                 boxWidth - 30f, 1, true);
        font.setColor(Color.WHITE);
    }
    
    /**
     * Sets the font for rendering.
     */
    public void setFont(BitmapFont font) {
        this.font = font;
    }
    
    /**
     * Resets hint tracking for a new session.
     */
    public void resetSession() {
        hintsShownThisSession = 0;
        idleTimer = 0f;
        randomTipTimer = 0f;
        deathsInArea = 0;
    }
    
    /**
     * Resets all shown hints (shows all hints again).
     */
    public void resetAllHints() {
        shownHintIds.clear();
        resetSession();
    }
    
    // Settings
    public void setHintsEnabled(boolean enabled) { this.hintsEnabled = enabled; }
    public boolean areHintsEnabled() { return hintsEnabled; }
    public void setShowRandomTips(boolean show) { this.showRandomTips = show; }
    public void setRandomTipInterval(float seconds) { this.randomTipInterval = seconds; }
    public boolean isShowingHint() { return isShowing; }
    
    /**
     * Disposes of resources.
     */
    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }
    
    /**
     * Context information for hint evaluation.
     */
    public static class HintContext {
        public boolean playerMoving;
        public float playerHealthPercent;
        public int playerTileX;
        public int playerTileY;
        public boolean nearEnemy;
        public boolean nearExit;
        public boolean hasAllKeys;
        public boolean hasTimeLimit;
        public float timeRemainingPercent;
        public int coinsCollected;
        public int totalCoins;
    }
}
