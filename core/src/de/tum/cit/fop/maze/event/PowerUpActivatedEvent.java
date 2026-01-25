package de.tum.cit.fop.maze.event;

/**
 * Event fired when a power-up is activated.
 */
public class PowerUpActivatedEvent extends GameEvent {
    
    private final String powerUpType;
    private final float duration;
    
    public PowerUpActivatedEvent(String powerUpType, float duration) {
        super();
        this.powerUpType = powerUpType;
        this.duration = duration;
    }
    
    public String getPowerUpType() { return powerUpType; }
    public float getDuration() { return duration; }
}
