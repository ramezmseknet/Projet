package de.tum.cit.fop.maze.event;

/**
 * Event fired when the player collects a key.
 */
public class KeyCollectedEvent extends GameEvent {

    private final String keyId;
    private final int totalKeysCollected;
    private final int keysRequired;

    public KeyCollectedEvent(String keyId, int totalKeysCollected, int keysRequired) {
        super();
        this.keyId = keyId;
        this.totalKeysCollected = totalKeysCollected;
        this.keysRequired = keysRequired;
    }

    public String getKeyId() {
        return keyId;
    }

    public int getTotalKeysCollected() {
        return totalKeysCollected;
    }

    public int getKeysRequired() {
        return keysRequired;
    }

    public boolean hasAllKeys() {
        return totalKeysCollected >= keysRequired;
    }
}
