package de.tum.cit.fop.maze.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/**
 * Manages screen-wide visual effects like shake, flash, and vignette.
 */
@SuppressWarnings("unused")
public class ScreenEffects {

    // Screen shake
    private float shakeIntensity;
    private float shakeDuration;
    private float shakeTimer;
    private Vector2 shakeOffset;
    private boolean isShaking;

    // Screen flash
    private Color flashColor;
    private float flashDuration;
    private float flashTimer;
    private float flashAlpha;
    private boolean isFlashing;

    // Damage vignette
    private float vignetteIntensity;
    private float vignetteTargetIntensity;
    private Color vignetteColor;

    // Slow motion effect
    private float timeScale;
    private float targetTimeScale;
    private float slowMoDuration;
    private float slowMoTimer;

    // Color overlay
    private Color overlayColor;
    private float overlayAlpha;

    // Fade in/out
    private float fadeAlpha;
    private float targetFadeAlpha;
    private float fadeDuration;
    private Runnable fadeCallback;

    private ShapeRenderer shapeRenderer;

    public ScreenEffects() {
        this.shakeOffset = new Vector2();
        this.isShaking = false;
        this.shakeIntensity = 0f;

        this.flashColor = new Color(1f, 1f, 1f, 0f);
        this.isFlashing = false;
        this.flashAlpha = 0f;

        this.vignetteIntensity = 0f;
        this.vignetteTargetIntensity = 0f;
        this.vignetteColor = new Color(0.5f, 0f, 0f, 1f);

        this.timeScale = 1f;
        this.targetTimeScale = 1f;

        this.overlayColor = new Color(0, 0, 0, 0);
        this.overlayAlpha = 0f;

        this.fadeAlpha = 0f;
        this.targetFadeAlpha = 0f;
        this.fadeDuration = 0.5f;

        this.shapeRenderer = new ShapeRenderer();
    }

    /**
     * Updates all screen effects.
     * 
     * @param deltaTime Raw delta time (before time scale)
     * @return Adjusted delta time with time scale applied
     */
    public float update(float deltaTime) {
        // Update time scale
        timeScale = MathUtils.lerp(timeScale, targetTimeScale, deltaTime * 5f);

        if (slowMoTimer > 0) {
            slowMoTimer -= deltaTime;
            if (slowMoTimer <= 0) {
                targetTimeScale = 1f;
            }
        }

        // Apply time scale to get actual delta
        float scaledDelta = deltaTime * timeScale;

        // Update shake
        updateShake(deltaTime);

        // Update flash
        updateFlash(deltaTime);

        // Update vignette
        vignetteIntensity = MathUtils.lerp(vignetteIntensity, vignetteTargetIntensity, deltaTime * 3f);

        // Update fade
        updateFade(deltaTime);

        return scaledDelta;
    }

    private void updateShake(float deltaTime) {
        if (isShaking) {
            shakeTimer -= deltaTime;

            if (shakeTimer <= 0) {
                isShaking = false;
                shakeOffset.set(0, 0);
            } else {
                // Calculate shake offset with decay
                float progress = shakeTimer / shakeDuration;
                float intensity = shakeIntensity * progress;

                shakeOffset.x = MathUtils.random(-intensity, intensity);
                shakeOffset.y = MathUtils.random(-intensity, intensity);
            }
        }
    }

    private void updateFlash(float deltaTime) {
        if (isFlashing) {
            flashTimer -= deltaTime;

            if (flashTimer <= 0) {
                isFlashing = false;
                flashAlpha = 0f;
            } else {
                // Flash fades out
                float progress = flashTimer / flashDuration;
                flashAlpha = progress * flashColor.a;
            }
        }
    }

    private void updateFade(float deltaTime) {
        if (Math.abs(fadeAlpha - targetFadeAlpha) > 0.01f) {
            float fadeSpeed = 1f / fadeDuration;
            if (fadeAlpha < targetFadeAlpha) {
                fadeAlpha = Math.min(targetFadeAlpha, fadeAlpha + fadeSpeed * deltaTime);
            } else {
                fadeAlpha = Math.max(targetFadeAlpha, fadeAlpha - fadeSpeed * deltaTime);
            }

            // Check if fade complete
            if (Math.abs(fadeAlpha - targetFadeAlpha) < 0.01f && fadeCallback != null) {
                fadeCallback.run();
                fadeCallback = null;
            }
        }
    }

    /**
     * Triggers a screen shake effect.
     * 
     * @param intensity Shake intensity in pixels
     * @param duration  Duration in seconds
     */
    public void shake(float intensity, float duration) {
        this.shakeIntensity = intensity;
        this.shakeDuration = duration;
        this.shakeTimer = duration;
        this.isShaking = true;
    }

    /**
     * Light shake for minor events.
     */
    public void shakeLight() {
        shake(3f, 0.15f);
    }

    /**
     * Medium shake for damage.
     */
    public void shakeMedium() {
        shake(6f, 0.25f);
    }

    /**
     * Heavy shake for major events.
     */
    public void shakeHeavy() {
        shake(12f, 0.4f);
    }

    /**
     * Triggers a screen flash effect.
     * 
     * @param color    Flash color
     * @param duration Duration in seconds
     */
    public void flash(Color color, float duration) {
        this.flashColor.set(color);
        this.flashDuration = duration;
        this.flashTimer = duration;
        this.flashAlpha = color.a;
        this.isFlashing = true;
    }

    /**
     * White flash for pickups.
     */
    public void flashWhite() {
        flash(new Color(1f, 1f, 1f, 0.5f), 0.15f);
    }

    /**
     * Red flash for damage.
     */
    public void flashRed() {
        flash(new Color(1f, 0f, 0f, 0.4f), 0.2f);
    }

    /**
     * Gold flash for achievements.
     */
    public void flashGold() {
        flash(new Color(1f, 0.8f, 0f, 0.4f), 0.3f);
    }

    /**
     * Sets damage vignette intensity.
     * 
     * @param intensity 0-1 intensity
     */
    public void setVignetteIntensity(float intensity) {
        this.vignetteTargetIntensity = MathUtils.clamp(intensity, 0f, 1f);
    }

    /**
     * Sets vignette based on player health.
     * 
     * @param healthPercent 0-1 health percentage
     */
    public void updateVignetteForHealth(float healthPercent) {
        // Show vignette when health is below 50%
        if (healthPercent < 0.5f) {
            setVignetteIntensity((0.5f - healthPercent) * 1.5f);
        } else {
            setVignetteIntensity(0f);
        }
    }

    /**
     * Triggers slow motion effect.
     * 
     * @param scale    Time scale (0.5 = half speed)
     * @param duration Duration in real seconds
     */
    public void slowMotion(float scale, float duration) {
        this.targetTimeScale = scale;
        this.slowMoDuration = duration;
        this.slowMoTimer = duration;
    }

    /**
     * Fades the screen to black.
     * 
     * @param duration Fade duration
     * @param callback Called when fade completes
     */
    public void fadeOut(float duration, Runnable callback) {
        this.fadeDuration = duration;
        this.targetFadeAlpha = 1f;
        this.fadeCallback = callback;
    }

    /**
     * Fades the screen from black.
     * 
     * @param duration Fade duration
     */
    public void fadeIn(float duration) {
        this.fadeDuration = duration;
        this.targetFadeAlpha = 0f;
    }

    /**
     * Sets screen to black immediately.
     */
    public void setBlack() {
        this.fadeAlpha = 1f;
        this.targetFadeAlpha = 1f;
    }

    /**
     * Renders all overlay effects.
     * Call after rendering game content but before UI.
     */
    public void render(SpriteBatch batch) {
        batch.end();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Render flash
        if (flashAlpha > 0) {
            shapeRenderer.setColor(flashColor.r, flashColor.g, flashColor.b, flashAlpha);
            shapeRenderer.rect(0, 0, screenWidth, screenHeight);
        }

        // Render vignette
        if (vignetteIntensity > 0) {
            renderVignette(screenWidth, screenHeight);
        }

        // Render fade overlay
        if (fadeAlpha > 0) {
            shapeRenderer.setColor(0, 0, 0, fadeAlpha);
            shapeRenderer.rect(0, 0, screenWidth, screenHeight);
        }

        // Render color overlay
        if (overlayAlpha > 0) {
            shapeRenderer.setColor(overlayColor.r, overlayColor.g, overlayColor.b, overlayAlpha);
            shapeRenderer.rect(0, 0, screenWidth, screenHeight);
        }

        shapeRenderer.end();

        batch.begin();
    }

    /**
     * Renders the damage vignette effect.
     */
    private void renderVignette(float screenWidth, float screenHeight) {
        // Draw gradient rectangles from edges
        float vignetteSize = Math.min(screenWidth, screenHeight) * 0.3f * vignetteIntensity;
        float alpha = vignetteIntensity * 0.6f;

        // Left edge
        for (int i = 0; i < 10; i++) {
            float x = i * vignetteSize / 10f;
            float a = alpha * (1f - i / 10f);
            shapeRenderer.setColor(vignetteColor.r, vignetteColor.g, vignetteColor.b, a);
            shapeRenderer.rect(x, 0, vignetteSize / 10f, screenHeight);
        }

        // Right edge
        for (int i = 0; i < 10; i++) {
            float x = screenWidth - (i + 1) * vignetteSize / 10f;
            float a = alpha * (1f - i / 10f);
            shapeRenderer.setColor(vignetteColor.r, vignetteColor.g, vignetteColor.b, a);
            shapeRenderer.rect(x, 0, vignetteSize / 10f, screenHeight);
        }

        // Top edge
        for (int i = 0; i < 10; i++) {
            float y = screenHeight - (i + 1) * vignetteSize / 10f;
            float a = alpha * (1f - i / 10f);
            shapeRenderer.setColor(vignetteColor.r, vignetteColor.g, vignetteColor.b, a);
            shapeRenderer.rect(0, y, screenWidth, vignetteSize / 10f);
        }

        // Bottom edge
        for (int i = 0; i < 10; i++) {
            float y = i * vignetteSize / 10f;
            float a = alpha * (1f - i / 10f);
            shapeRenderer.setColor(vignetteColor.r, vignetteColor.g, vignetteColor.b, a);
            shapeRenderer.rect(0, y, screenWidth, vignetteSize / 10f);
        }
    }

    // Getters
    public Vector2 getShakeOffset() {
        return shakeOffset;
    }

    public float getTimeScale() {
        return timeScale;
    }

    public boolean isShaking() {
        return isShaking;
    }

    public boolean isFlashing() {
        return isFlashing;
    }

    public float getFadeAlpha() {
        return fadeAlpha;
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
