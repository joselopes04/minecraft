package jogo.gameobject.character;

import static jogo.config.MobConfig.Enemy.*;

/**
 * NPC hostil com ataque corpo a corpo (zombies). O ataque e o seu cooldown
 * ficam num {@link MeleeAttack}.
 */
public abstract class Enemy extends Npc {

    /** Ataque corpo a corpo (o cão usa a mesma classe). */
    private final MeleeAttack melee;

    /**
     * Cria o inimigo com o seu ataque corpo a corpo.
     *
     * @param name nome do inimigo
     * @param maxHealth vida máxima
     * @param attackDamage dano de cada ataque
     * @param attackRange distância máxima de ataque (m)
     * @param attackCooldown segundos entre ataques
     */
    protected Enemy(String name, int maxHealth, int attackDamage, float attackRange, float attackCooldown) {
        super(name, maxHealth);
        this.melee = new MeleeAttack(attackDamage, attackRange, attackCooldown,
                KNOCKBACK_HORIZONTAL, KNOCKBACK_VERTICAL);
    }

    /**
     * Devolve o alcance do ataque.
     *
     * @return distância máxima de ataque (m)
     */
    public float getAttackRange() {
        return melee.getRange();
    }

    /**
     * Tem de ser chamado em cada frame para o cooldown ir descendo.
     *
     * @param tpf tempo do frame, em segundos
     */
    protected void updateCooldown(float tpf) {
        melee.tick(tpf);
    }

    /**
     * Diz se pode atacar agora.
     *
     * @param distance distância ao alvo (m)
     * @return true se o alvo está ao alcance e o cooldown acabou
     */
    protected boolean canAttack(float distance) {
        return melee.canAttack(distance);
    }

    /**
     * Ataca o alvo e reinicia o cooldown.
     *
     * @param target personagem atingida
     */
    protected void attack(Character target) {
        melee.hit(position, target);
    }
}
