package jogo.gameobject.character;

import jogo.gameobject.GameObject;

public abstract class Character extends GameObject {

    private int maxHealth;
    private int health;

    protected Character(String name, int maxHealth) {
        super(name);
        this.maxHealth = maxHealth;
        this.health = this.maxHealth;
    }

    public int getHealth() { return health; }

    public void setHealth(int health) { 
        this.health = Math.max(0, Math.min(health, maxHealth));
        if (this.health == 0) {
            onDeath();
        }
    }

    public boolean isAlive() {
        return health > 0;
    }

    public boolean isDead() {
        return health <= 0;
    }

    public void takeDamage(int amount) {
        if (amount <= 0 || isDead()) return;
        setHealth(health - amount);
    }

    public void heal(int amount) {
        if (amount <= 0 || isDead()) return;
        setHealth(health + amount);
    }

    protected void onDeath() {}
}
