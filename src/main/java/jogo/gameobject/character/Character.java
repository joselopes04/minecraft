package jogo.gameobject.character;

import jogo.config.WorldConfig;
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

    public int getMaxHealth() { return maxHealth; }

    protected void onDeath() {}

    private float lavaCooldown = 0f; // tempo até a lava poder voltar a queimar

    /** Chamar uma vez por frame: dentro de lava, perde vida ao entrar e depois a intervalos regulares. */
    public void updateLavaDamage(boolean inLava, float tpf) {
        lavaCooldown = Math.max(0f, lavaCooldown - tpf); // também desce fora da lava: entrar e sair não queima mais
        if (!inLava || lavaCooldown > 0f || isDead()) return;
        lavaCooldown = WorldConfig.Lava.DAMAGE_INTERVAL;
        takeDamage(WorldConfig.Lava.DAMAGE);
        if (isAlive()) onHit();
    }
    
    private boolean knockbackPending = false;
    private float knockbackDirX, knockbackDirZ;
    private float knockbackHorizontal, knockbackVertical;

    // Dano + knockback numa direção (ex.: para onde a câmara olha)
    public void hit(int damage, float dirX, float dirZ, float horizontalForce, float verticalForce) {
        takeDamage(damage);
        if (!isAlive()) return;
        onHit();
        applyKnockback(dirX, dirZ, horizontalForce, verticalForce);
    }

    protected void onHit() {}

    // Guarda um pedido de knockback numa direção (normalizada aqui)
    public void applyKnockback(float dirX, float dirZ, float horizontalForce, float verticalForce) {
        float len = (float) Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (len < 0.0001f) { // sem direção: escolhe uma qualquer
            dirX = 0f;
            dirZ = 1f;
            len = 1f;
        }
        knockbackDirX = dirX / len;
        knockbackDirZ = dirZ / len;
        knockbackHorizontal = horizontalForce;
        knockbackVertical = verticalForce;
        knockbackPending = true;
    }

    // Knockback para longe de quem atacou
    public void knockbackFrom(float fromX, float fromZ, float horizontalForce, float verticalForce) {
        applyKnockback(position.x - fromX, position.z - fromZ, horizontalForce, verticalForce);
    }

    // Devolve true uma vez por pedido
    public boolean consumeKnockback() {
        boolean k = knockbackPending;
        knockbackPending = false;
        return k;
    }

    public float getKnockbackDirX() { return knockbackDirX; }
    public float getKnockbackDirZ() { return knockbackDirZ; }
    public float getKnockbackHorizontal() { return knockbackHorizontal; }
    public float getKnockbackVertical() { return knockbackVertical; }
}
