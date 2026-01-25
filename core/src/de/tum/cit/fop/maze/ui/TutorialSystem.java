package de.tum.cit.fop.maze.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import com.badlogic.gdx.math.Vector2;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Interactive tutorial system that guides players through game mechanics.
 * Shows contextual hints, highlights UI elements, and tracks tutorial progress.
 */
public class TutorialSystem {

    /**
     * Tutorial step definition.
     */
    public static class TutorialStep {
        public final String id;
        public final String title;
        public final String message;
        public final TutorialTrigger trigger;
        public final Vector2 highlightPosition;
        public final Vector2 highlightSize;
        public final float displayDuration;
        public final boolean requiresAction;
        public final String requiredAction;

        public TutorialStep(String id, String title, String message, TutorialTrigger trigger,
                Vector2 highlightPos, Vector2 highlightSize, float duration,
                boolean requiresAction, String requiredAction) {
            this.id = id;
            this.title = title;
            this.message = message;
            this.trigger = trigger;
            this.highlightPosition = highlightPos;
            this.highlightSize = highlightSize;
            this.displayDuration = duration;
            this.requiresAction = requiresAction;
            this.requiredAction = requiredAction;
        }

        public TutorialStep(String id, String title, String message, TutorialTrigger trigger) {
            this(id, title, message, trigger, null, null, 5f, false, null);
        }
    }

    /**
     * Triggers for showing tutorial steps.
     */
    public enum TutorialTrigger {
        GAME_START,
        FIRST_MOVE,
        FIRST_KEY,
        FIRST_ENEMY,
        FIRST_POWERUP,
        LOW_HEALTH,
        NEAR_EXIT,
        ALL_KEYS_COLLECTED,
        LEVEL_COMPLETE,
        MANUAL
    }

    // Tutorial state
    private Queue<TutorialStep> pendingSteps;
    private TutorialStep currentStep;
    private List<String> completedStepIds;
    private boolean tutorialEnabled;
    private boolean tutorialActive;
    private float stepTimer;

    // Visual settings
    private BitmapFont titleFont;
    private BitmapFont messageFont;
    private ShapeRenderer shapeRenderer;
    private GlyphLayout glyphLayout;

    private Color backgroundColor;
    private Color borderColor;
    private Color titleColor;
    private Color messageColor;
    private Color highlightColor;

    private float popupWidth;
    private float popupPadding;
    private float animationProgress;
    private float pulseTime;

    // Callbacks
    private TutorialCallback callback;

    public interface TutorialCallback {
        void onStepStarted(TutorialStep step);

        void onStepCompleted(TutorialStep step);

        void onTutorialCompleted();
    }

    public TutorialSystem() {
        this.pendingSteps = new LinkedList<>();
        this.completedStepIds = new ArrayList<>();
        this.tutorialEnabled = true;
        this.tutorialActive = false;
        this.stepTimer = 0f;

        this.shapeRenderer = new ShapeRenderer();
        this.glyphLayout = new GlyphLayout();

        // Default colors
        this.backgroundColor = new Color(0f, 0f, 0f, 0.85f);
        this.borderColor = new Color(0.3f, 0.7f, 1f, 1f);
        this.titleColor = new Color(1f, 0.9f, 0.2f, 1f);
        this.messageColor = Color.WHITE;
        this.highlightColor = new Color(1f, 0.8f, 0f, 0.5f);

        this.popupWidth = 400f;
        this.popupPadding = 20f;
        this.animationProgress = 0f;
        this.pulseTime = 0f;

        // Initialize with default tutorial steps
        initializeDefaultTutorial();
    }

    /**
     * Sets up the default tutorial for first-time players.
     */
    private void initializeDefaultTutorial() {
        addStep(new TutorialStep(
                "welcome",
                "Welcome to Maze Runner!",
                "Navigate through the maze, collect keys, and reach the exit.\n" +
                        "Avoid enemies and traps along the way!",
                TutorialTrigger.GAME_START));

        addStep(new TutorialStep(
                "movement",
                "Movement",
                "Use WASD or Arrow Keys to move.\n" +
                        "Hold SHIFT to run faster (uses more stamina).",
                TutorialTrigger.GAME_START));

        addStep(new TutorialStep(
                "collect_keys",
                "Collect Keys",
                "Find and collect all keys to unlock the exit.\n" +
                        "Keys are shown as golden icons on the map.",
                TutorialTrigger.FIRST_KEY));

        addStep(new TutorialStep(
                "enemies",
                "Watch Out!",
                "Enemies patrol the maze and will chase you if spotted.\n" +
                        "Avoid them or use power-ups to escape!",
                TutorialTrigger.FIRST_ENEMY));

        addStep(new TutorialStep(
                "powerups",
                "Power-Ups",
                "Collect power-ups for temporary abilities:\n" +
                        "• Speed Boost - Move faster\n" +
                        "• Shield - Block one hit\n" +
                        "• Freeze - Stop enemies temporarily",
                TutorialTrigger.FIRST_POWERUP));

        addStep(new TutorialStep(
                "health_warning",
                "Low Health!",
                "You're running low on health!\n" +
                        "Collect hearts to restore lives, or be more careful.",
                TutorialTrigger.LOW_HEALTH));

        addStep(new TutorialStep(
                "exit_nearby",
                "Exit Found!",
                "The exit is nearby!\n" +
                        "Make sure you have all keys before entering.",
                TutorialTrigger.NEAR_EXIT));

        addStep(new TutorialStep(
                "all_keys",
                "All Keys Collected!",
                "You have all the keys!\n" +
                        "Head to the exit to complete the level.",
                TutorialTrigger.ALL_KEYS_COLLECTED));
    }

    /**
     * Adds a tutorial step.
     */
    public void addStep(TutorialStep step) {
        pendingSteps.add(step);
    }

    /**
     * Triggers tutorial steps matching the given trigger type.
     */
    public void trigger(TutorialTrigger trigger) {
        if (!tutorialEnabled)
            return;

        // Find matching step that hasn't been completed
        for (TutorialStep step : pendingSteps) {
            if (step.trigger == trigger && !completedStepIds.contains(step.id)) {
                showStep(step);
                return;
            }
        }
    }

    /**
     * Shows a specific tutorial step.
     */
    private void showStep(TutorialStep step) {
        currentStep = step;
        tutorialActive = true;
        stepTimer = 0f;
        animationProgress = 0f;

        if (callback != null) {
            callback.onStepStarted(step);
        }
    }

    /**
     * Completes the current step.
     */
    public void completeCurrentStep() {
        if (currentStep != null) {
            completedStepIds.add(currentStep.id);
            pendingSteps.remove(currentStep);

            if (callback != null) {
                callback.onStepCompleted(currentStep);
            }

            currentStep = null;
            tutorialActive = false;

            // Check if tutorial is complete
            if (pendingSteps.isEmpty() && callback != null) {
                callback.onTutorialCompleted();
            }
        }
    }

    /**
     * Skips the current tutorial step.
     */
    public void skipCurrentStep() {
        completeCurrentStep();
    }

    /**
     * Skips all remaining tutorial steps.
     */
    public void skipAll() {
        while (currentStep != null || !pendingSteps.isEmpty()) {
            if (currentStep != null) {
                completeCurrentStep();
            }
            if (!pendingSteps.isEmpty()) {
                TutorialStep next = pendingSteps.poll();
                completedStepIds.add(next.id);
            }
        }
        tutorialActive = false;
    }

    /**
     * Notifies of a player action (for required-action steps).
     */
    public void notifyAction(String action) {
        if (currentStep != null && currentStep.requiresAction) {
            if (action.equals(currentStep.requiredAction)) {
                completeCurrentStep();
            }
        }
    }

    /**
     * Updates the tutorial system.
     */
    public void update(float deltaTime) {
        if (!tutorialActive || currentStep == null)
            return;

        // Animate popup
        if (animationProgress < 1f) {
            animationProgress = Math.min(1f, animationProgress + deltaTime * 3f);
        }

        // Pulse highlight
        pulseTime += deltaTime * 2f;

        // Auto-advance timed steps
        if (!currentStep.requiresAction) {
            stepTimer += deltaTime;
            if (stepTimer >= currentStep.displayDuration) {
                completeCurrentStep();
            }
        }
    }

    /**
     * Renders the tutorial overlay.
     */
    public void render(SpriteBatch batch) {
        if (!tutorialActive || currentStep == null || titleFont == null || messageFont == null)
            return;

        batch.end();

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        // Calculate popup dimensions
        glyphLayout.setText(messageFont, currentStep.message, messageColor,
                popupWidth - popupPadding * 2, -1, true);
        float messageHeight = glyphLayout.height;
        float popupHeight = messageHeight + popupPadding * 3 + 30f; // Extra for title

        // Apply animation
        float animatedWidth = popupWidth * animationProgress;
        float animatedHeight = popupHeight * animationProgress;

        // Center popup
        float popupX = (screenWidth - animatedWidth) / 2f;
        float popupY = screenHeight - animatedHeight - 50f; // Near top of screen

        // Draw highlight if specified
        if (currentStep.highlightPosition != null && currentStep.highlightSize != null) {
            renderHighlight(currentStep.highlightPosition, currentStep.highlightSize);
        }

        // Draw popup background
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(backgroundColor);
        shapeRenderer.rect(popupX, popupY, animatedWidth, animatedHeight);
        shapeRenderer.end();

        // Draw border
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(borderColor);
        shapeRenderer.rect(popupX, popupY, animatedWidth, animatedHeight);
        shapeRenderer.end();

        // Draw text
        batch.begin();

        if (animationProgress > 0.5f) {
            // Draw title
            titleFont.setColor(titleColor);
            titleFont.draw(batch, currentStep.title,
                    popupX + popupPadding,
                    popupY + animatedHeight - popupPadding);

            // Draw message
            messageFont.setColor(messageColor);
            messageFont.draw(batch, currentStep.message,
                    popupX + popupPadding,
                    popupY + animatedHeight - popupPadding - 35f,
                    animatedWidth - popupPadding * 2, -1, true);

            // Draw skip hint
            if (!currentStep.requiresAction) {
                float progress = stepTimer / currentStep.displayDuration;
                String hint = String.format("(%.0f%%) Press SPACE to skip", progress * 100);
                messageFont.setColor(0.6f, 0.6f, 0.6f, 1f);
                messageFont.draw(batch, hint,
                        popupX + popupPadding,
                        popupY + popupPadding + 15f);
            } else {
                messageFont.setColor(0.8f, 0.8f, 0.2f, 1f);
                messageFont.draw(batch, "Complete the action to continue...",
                        popupX + popupPadding,
                        popupY + popupPadding + 15f);
            }
        }
    }

    /**
     * Renders the highlight effect around a UI element.
     */
    private void renderHighlight(Vector2 position, Vector2 size) {
        float pulse = 0.3f + (float) Math.sin(pulseTime) * 0.2f;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        Gdx.gl.glLineWidth(3f);
        shapeRenderer.setColor(highlightColor.r, highlightColor.g, highlightColor.b, pulse);
        shapeRenderer.rect(position.x - 5, position.y - 5, size.x + 10, size.y + 10);
        shapeRenderer.end();

        // Draw pulsing corners
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(highlightColor.r, highlightColor.g, highlightColor.b, pulse);
        float cornerSize = 10f;
        // Top-left
        shapeRenderer.rect(position.x - 5, position.y + size.y - 5, cornerSize, 3);
        shapeRenderer.rect(position.x - 5, position.y + size.y - 5 - cornerSize, 3, cornerSize);
        // Top-right
        shapeRenderer.rect(position.x + size.x - 5 - cornerSize + 10, position.y + size.y - 5, cornerSize, 3);
        shapeRenderer.rect(position.x + size.x + 2, position.y + size.y - 5 - cornerSize, 3, cornerSize);
        // Bottom-left
        shapeRenderer.rect(position.x - 5, position.y - 5, cornerSize, 3);
        shapeRenderer.rect(position.x - 5, position.y - 5, 3, cornerSize);
        // Bottom-right
        shapeRenderer.rect(position.x + size.x - 5 - cornerSize + 10, position.y - 5, cornerSize, 3);
        shapeRenderer.rect(position.x + size.x + 2, position.y - 5, 3, cornerSize);
        shapeRenderer.end();

        Gdx.gl.glLineWidth(1f);
    }

    /**
     * Sets fonts for rendering.
     */
    public void setFonts(BitmapFont titleFont, BitmapFont messageFont) {
        this.titleFont = titleFont;
        this.messageFont = messageFont;
    }

    /**
     * Sets the callback for tutorial events.
     */
    public void setCallback(TutorialCallback callback) {
        this.callback = callback;
    }

    /**
     * Checks if the tutorial is currently showing.
     */
    public boolean isActive() {
        return tutorialActive;
    }

    /**
     * Enables or disables the tutorial system.
     */
    public void setEnabled(boolean enabled) {
        this.tutorialEnabled = enabled;
        if (!enabled) {
            tutorialActive = false;
            currentStep = null;
        }
    }

    public boolean isEnabled() {
        return tutorialEnabled;
    }

    /**
     * Resets the tutorial for a new game.
     */
    public void reset() {
        pendingSteps.clear();
        completedStepIds.clear();
        currentStep = null;
        tutorialActive = false;
        initializeDefaultTutorial();
    }

    /**
     * Gets completed step IDs for saving.
     */
    public List<String> getCompletedStepIds() {
        return new ArrayList<>(completedStepIds);
    }

    /**
     * Sets completed steps (for loading save data).
     */
    public void setCompletedStepIds(List<String> stepIds) {
        this.completedStepIds = new ArrayList<>(stepIds);
        // Remove completed steps from pending
        pendingSteps.removeIf(step -> completedStepIds.contains(step.id));
    }

    /**
     * Disposes of resources.
     */
    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }
}
