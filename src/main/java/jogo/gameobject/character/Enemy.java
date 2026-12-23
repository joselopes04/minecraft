package jogo.gameobject.character;

import static jogo.config.MobConfig.Enemy.*;

public abstract class Enemy extends Npc {

    private final MeleeAttack melee; // ataque corpo a corpo (o cão usa a mesma classe)

    protected Enemy(String name, int maxHealth, int attackDamage, float attackRange, float attackCooldown) {
        super(name, maxHealth);
        this.melee = new MeleeAttack(attackDamage, attackRange, attackCooldown,
                KNOCKBACK_HORIZONTAL, KNOCKBACK_VERTICAL);
    }

    public float getAttackRange() {
        return melee.getRange();
    }

    // Must be called every frame so the cooldown goes down.
    protected void updateCooldown(float tpf) {
        melee.tick(tpf);
    }

    // True if the target is in range and the cooldown is over.
    protected boolean canAttack(float distance) {
        return melee.canAttack(distance);
    }

    // Hits the target and restarts the cooldown.
    protected void attack(Character target) {
        melee.hit(position, target);
    }
}
