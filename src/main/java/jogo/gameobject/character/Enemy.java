package jogo.gameobject.character;

public abstract class Enemy extends Npc {

    private static final float KNOCKBACK_HORIZONTAL = 9f;  // velocidade horizontal do empurrão (m/s)
    private static final float KNOCKBACK_VERTICAL = 3.75f; // velocidade do saltinho (m/s)

    private final int attackDamage;
    private final float attackRange;
    private final float attackCooldown;
    private float cooldownTimer = 0f;

    protected Enemy(String name, int maxHealth, int attackDamage, float attackRange, float attackCooldown) {
        super(name, maxHealth);
        this.attackDamage = attackDamage;
        this.attackRange = attackRange;
        this.attackCooldown = attackCooldown;
    }

    public float getAttackRange() {
        return attackRange;
    }

    // Must be called every frame so the cooldown goes down.
    protected void updateCooldown(float tpf) {
        cooldownTimer = Math.max(0f, cooldownTimer - tpf);
    }

    // True if the target is in range and the cooldown is over.
    protected boolean canAttack(float distance) {
        return distance <= attackRange && cooldownTimer <= 0f;
    }

    // Hits the target and restarts the cooldown.
    protected void attack(Character target) {
        // hit() aplica o dano (com armadura, no caso do jogador), chama onHit (ex.: o cão chora) e faz knockback
        float dirX = target.getPosition().x - position.x;
        float dirZ = target.getPosition().z - position.z;
        target.hit(attackDamage, dirX, dirZ, KNOCKBACK_HORIZONTAL, KNOCKBACK_VERTICAL);
        cooldownTimer = attackCooldown;
    }
}