package de.tum.cit.fop.maze.event;

import de.tum.cit.fop.maze.entity.enemy.Enemy;

/**
 * Event fired when an enemy takes damage from the player.
 */
public class EnemyDamagedEvent extends GameEvent {

    private final Enemy enemy;
    private final int damageAmount;
    private final int newHealth;

    public EnemyDamagedEvent(Enemy enemy, int damageAmount) {
        super();
        this.enemy = enemy;
        this.damageAmount = damageAmount;
        this.newHealth = enemy.getHealth();
    }

    public Enemy getEnemy() { return enemy; }
    public int getDamageAmount() { return damageAmount; }
    public int getNewHealth() { return newHealth; }
}
