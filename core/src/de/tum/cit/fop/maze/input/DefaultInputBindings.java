package de.tum.cit.fop.maze.input;

import com.badlogic.gdx.Input;
import java.util.EnumMap;
import java.util.Map;

/**
 * Default input bindings with hardcoded key mappings.
 * Serves as fallback and base implementation.
 */
public class DefaultInputBindings implements InputBindings {
    
    protected final Map<Action, Integer> bindings;
    
    public DefaultInputBindings() {
        bindings = new EnumMap<>(Action.class);
        resetToDefaults();
    }
    
    @Override
    public int getKey(Action action) {
        return bindings.getOrDefault(action, Input.Keys.UNKNOWN);
    }
    
    @Override
    public void setKey(Action action, int keycode) {
        bindings.put(action, keycode);
    }
    
    @Override
    public void resetToDefaults() {
        bindings.clear();
        
        // Movement - WASD + Arrow keys (primary bindings)
        bindings.put(Action.MOVE_UP, Input.Keys.W);
        bindings.put(Action.MOVE_DOWN, Input.Keys.S);
        bindings.put(Action.MOVE_LEFT, Input.Keys.A);
        bindings.put(Action.MOVE_RIGHT, Input.Keys.D);
        
        // Modifiers
        bindings.put(Action.RUN, Input.Keys.SHIFT_LEFT);
        bindings.put(Action.PAUSE, Input.Keys.ESCAPE);
        bindings.put(Action.INTERACT, Input.Keys.F);
        
        // Camera
        bindings.put(Action.ZOOM_IN, Input.Keys.EQUALS);
        bindings.put(Action.ZOOM_OUT, Input.Keys.MINUS);
        
        // Debug
        bindings.put(Action.CONSOLE, Input.Keys.GRAVE); // ` key
    }
    
    @Override
    public void save() {
        // Default implementation does nothing
        // Override in JsonInputBindings for persistence
    }
    
    @Override
    public void load() {
        // Default implementation does nothing
        // Override in JsonInputBindings for persistence
    }
    
    /**
     * Checks if movement in any direction is pressed.
     * Also checks arrow keys as secondary bindings.
     * @param action The movement action
     * @return true if the primary or secondary key is pressed
     */
    @Override
    public boolean isPressed(Action action) {
        boolean primary = InputBindings.super.isPressed(action);
        
        // Check arrow keys as secondary bindings for movement
        if (!primary) {
            switch (action) {
                case MOVE_UP:
                    return com.badlogic.gdx.Gdx.input.isKeyPressed(Input.Keys.UP);
                case MOVE_DOWN:
                    return com.badlogic.gdx.Gdx.input.isKeyPressed(Input.Keys.DOWN);
                case MOVE_LEFT:
                    return com.badlogic.gdx.Gdx.input.isKeyPressed(Input.Keys.LEFT);
                case MOVE_RIGHT:
                    return com.badlogic.gdx.Gdx.input.isKeyPressed(Input.Keys.RIGHT);
                case RUN:
                    return com.badlogic.gdx.Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
                default:
                    return false;
            }
        }
        return true;
    }
}
