package de.tum.cit.fop.maze.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

import com.badlogic.gdx.utils.Array;

/**
 * Simple particle system for visual effects.
 */
@SuppressWarnings("unused")
public class ParticleSystem {

    private ShapeRenderer shapeRenderer;
    private Array<Particle> particles;
    private boolean useExternalBatch;

    public ParticleSystem() {
        shapeRenderer = new ShapeRenderer();
        particles = new Array<>();
        useExternalBatch = false;
    }

    /**
     * Spawns a burst of particles at a position.
     * 
     * @param x     World X position
     * @param y     World Y position
     * @param count Number of particles
     * @param color Particle color
     */
    public void burst(float x, float y, int count, Color color) {
        for (int i = 0; i < count; i++) {
            float angle = MathUtils.random(360f);
            float speed = MathUtils.random(50f, 150f);
            float vx = MathUtils.cosDeg(angle) * speed;
            float vy = MathUtils.sinDeg(angle) * speed;

            Particle p = new Particle(
                    x, y, vx, vy,
                    MathUtils.random(0.5f, 1.5f), // lifetime
                    MathUtils.random(2f, 6f), // size
                    new Color(color));
            particles.add(p);
        }
    }

    /**
     * Spawns sparkle particles (for collecting items).
     */
    public void sparkle(float x, float y) {
        burst(x, y, 10, Color.YELLOW);
    }

    /**
     * Spawns damage particles (red burst).
     */
    public void damage(float x, float y) {
        burst(x, y, 15, Color.RED);
    }

    /**
     * Spawns heal particles (green rising).
     */
    public void heal(float x, float y) {
        for (int i = 0; i < 8; i++) {
            float vx = MathUtils.random(-20f, 20f);
            float vy = MathUtils.random(30f, 80f);

            Particle p = new Particle(
                    x + MathUtils.random(-10f, 10f),
                    y + MathUtils.random(-10f, 10f),
                    vx, vy,
                    1.0f,
                    MathUtils.random(3f, 5f),
                    new Color(0.2f, 1f, 0.3f, 1f));
            p.fadeOut = true;
            particles.add(p);
        }
    }

    /**
     * Spawns key collection particles (golden).
     */
    public void keyCollected(float x, float y) {
        for (int i = 0; i < 12; i++) {
            float angle = MathUtils.random(360f);
            float speed = MathUtils.random(40f, 100f);
            float vx = MathUtils.cosDeg(angle) * speed;
            float vy = MathUtils.sinDeg(angle) * speed;

            Particle p = new Particle(
                    x, y, vx, vy,
                    MathUtils.random(0.8f, 1.2f),
                    MathUtils.random(3f, 7f),
                    new Color(1f, 0.8f, 0.2f, 1f));
            p.fadeOut = true;
            particles.add(p);
        }
    }

    /**
     * Updates all particles.
     */
    public void update(float delta) {
        for (int i = particles.size - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.update(delta);

            if (!p.isAlive()) {
                particles.removeIndex(i);
            }
        }
    }

    /**
     * Renders all particles with the internal shape renderer.
     */
    public void render() {
        if (particles.size == 0)
            return;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (Particle p : particles) {
            shapeRenderer.setColor(p.color);
            shapeRenderer.circle(p.x, p.y, p.size);
        }
        shapeRenderer.end();
    }

    /**
     * Renders particles with a projection matrix.
     */
    public void render(com.badlogic.gdx.graphics.OrthographicCamera camera) {
        if (particles.size == 0)
            return;

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (Particle p : particles) {
            shapeRenderer.setColor(p.color);
            shapeRenderer.circle(p.x, p.y, p.size);
        }
        shapeRenderer.end();
    }

    /**
     * Gets the current particle count.
     */
    public int getParticleCount() {
        return particles.size;
    }

    /**
     * Clears all particles.
     */
    public void clear() {
        particles.clear();
    }

    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }

    /**
     * Individual particle.
     */
    private static class Particle {
        float x, y;
        float vx, vy;
        float lifetime;
        float maxLifetime;
        float size;
        Color color;
        boolean fadeOut;
        float gravity;

        Particle(float x, float y, float vx, float vy, float lifetime, float size, Color color) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.lifetime = lifetime;
            this.maxLifetime = lifetime;
            this.size = size;
            this.color = color;
            this.fadeOut = true;
            this.gravity = -50f;
        }

        void update(float delta) {
            x += vx * delta;
            y += vy * delta;
            vy += gravity * delta;

            lifetime -= delta;

            if (fadeOut) {
                float ratio = lifetime / maxLifetime;
                color.a = Math.max(0f, ratio);
            }

            // Shrink as it dies
            size *= 0.98f;
        }

        boolean isAlive() {
            return lifetime > 0 && size > 0.5f;
        }
    }
}
