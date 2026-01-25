package de.tum.cit.fop.maze.event;

import de.tum.cit.fop.maze.entity.enemy.Enemy;

/**
 * Event fired when an enemy is defeated (killed) by the player.
 */
public class EnemyDefeatedEvent extends GameEvent {

    private final Enemy enemy;
    private final float deathX;
    private final float deathY;
    private final int deathTileX;
    private final int deathTileY;

    public EnemyDefeatedEvent(Enemy enemy) {
        super();
        this.enemy = enemy;
        this.deathX = enemy.getPosition().x;
        this.deathY = enemy.getPosition().y;
        this.deathTileX = enemy.getTileX();
        this.deathTileY = enemy.getTileY();
    }

    public Enemy getEnemy() { return enemy; }
    public float getDeathX() { return deathX; }
    public float getDeathY() { return deathY; }
    public int getDeathTileX() { return deathTileX; }
    public int getDeathTileY() { return deathTileY; }
}
