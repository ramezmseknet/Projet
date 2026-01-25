package de.tum.cit.fop.maze.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;

/**
 * Handles screen transition effects like fade in/out.
 */
public class TransitionEffect {

    public enum Type {
        FADE_IN,
        FADE_OUT,
        FADE_THROUGH
    }

    private ShapeRenderer shapeRenderer;
    private float alpha;
    private float duration;
    private float elapsed;
    private Type type;
    private boolean active;
    private boolean complete;
    private Color color;
    private Runnable onComplete;

    public TransitionEffect() {
        shapeRenderer = new ShapeRenderer();
        color = new Color(0, 0, 0, 1);
        reset();
    }

    /**
     * Starts a new transition.
     * 
     * @param type       Transition type
     * @param duration   Duration in seconds
     * @param onComplete Callback when complete (can be null)
     */
    public void start(Type type, float duration, Runnable onComplete) {
        this.type = type;
        this.duration = duration;
        this.onComplete = onComplete;
        this.elapsed = 0f;
        this.active = true;
        this.complete = false;

        // Set initial alpha
        switch (type) {
            case FADE_IN:
                alpha = 1f; // Start opaque, fade to transparent
                break;
            case FADE_OUT:
                alpha = 0f; // Start transparent, fade to opaque
                break;
            case FADE_THROUGH:
                alpha = 0f; // Fade out then in
                break;
        }
    }

    /**
     * Starts a fade in effect.
     */
    public void fadeIn(float duration) {
        start(Type.FADE_IN, duration, null);
    }

    /**
     * Starts a fade out effect.
     */
    public void fadeOut(float duration, Runnable onComplete) {
        start(Type.FADE_OUT, duration, onComplete);
    }

    /**
     * Updates the transition.
     * 
     * @param delta Time since last frame
     */
    public void update(float delta) {
        if (!active)
            return;

        elapsed += delta;
        float progress = Math.min(elapsed / duration, 1f);

        switch (type) {
            case FADE_IN:
                alpha = 1f - progress;
                break;
            case FADE_OUT:
                alpha = progress;
                break;
            case FADE_THROUGH:
                // First half fade out, second half fade in
                if (progress < 0.5f) {
                    alpha = progress * 2f;
                } else {
                    alpha = 1f - ((progress - 0.5f) * 2f);
                }
                break;
        }

        if (progress >= 1f) {
            complete = true;
            active = false;
            if (onComplete != null) {
                onComplete.run();
            }
        }
    }

    /**
     * Renders the transition overlay.
     */
    public void render() {
        if (alpha <= 0f)
            return;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(color.r, color.g, color.b, alpha);
        shapeRenderer.rect(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    /**
     * Resets the transition state.
     */
    public void reset() {
        active = false;
        complete = false;
        alpha = 0f;
        elapsed = 0f;
        onComplete = null;
    }

    /**
     * Sets the transition color.
     */
    public void setColor(Color color) {
        this.color = color;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isComplete() {
        return complete;
    }

    public float getAlpha() {
        return alpha;
    }

    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }
}
