package de.tum.cit.fop.maze.event;

/**
 * Event fired when the player collects a coin.
 */
public class CoinCollectedEvent extends GameEvent {
    
    private final int value;
    private final int totalCoins;
    
    public CoinCollectedEvent(int value, int totalCoins) {
        super();
        this.value = value;
        this.totalCoins = totalCoins;
    }
    
    public int getValue() { return value; }
    public int getTotalCoins() { return totalCoins; }
}
