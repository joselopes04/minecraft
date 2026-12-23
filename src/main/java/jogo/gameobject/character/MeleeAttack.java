package jogo.gameobject.character;

import jogo.framework.math.Vec3;

/**
 * Ataque corpo a corpo com cooldown, usado por composição em quem ataca (inimigos e cão).
 * Antes, Enemy e Dog repetiam esta lógica (#118).
 */
public class MeleeAttack implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private final int damage;
    private final float range;
    private final float cooldown;
    private final float knockbackHorizontal;
    private final float knockbackVertical;
    private float cooldownTimer = 0f;

    /**
     * @param damage              dano de cada golpe
     * @param range               distância máxima (no plano XZ) a que acerta
     * @param cooldown            segundos entre golpes
     * @param knockbackHorizontal velocidade horizontal do empurrão no alvo (m/s)
     * @param knockbackVertical   velocidade do saltinho do alvo (m/s)
     */
    public MeleeAttack(int damage, float range, float cooldown, float knockbackHorizontal, float knockbackVertical) {
        this.damage = damage;
        this.range = range;
        this.cooldown = cooldown;
        this.knockbackHorizontal = knockbackHorizontal;
        this.knockbackVertical = knockbackVertical;
    }

    /** Desconta o tempo do cooldown: chamar em cada frame. */
    public void tick(float tpf) {
        cooldownTimer = Math.max(0f, cooldownTimer - tpf);
    }

    public float getRange() {
        return range;
    }

    /** @return true se o alvo está ao alcance */
    public boolean inRange(float distance) {
        return distance <= range;
    }

    /** @return true se o alvo está ao alcance e o cooldown já acabou */
    public boolean canAttack(float distance) {
        return inRange(distance) && cooldownTimer <= 0f;
    }

    /**
     * Acerta no alvo e recomeça o cooldown. O hit() do alvo aplica o dano (com armadura, no caso
     * do jogador), chama onHit (ex.: o cão chora) e faz o knockback para longe do atacante.
     *
     * @param from   posição de quem ataca
     * @param target quem leva o golpe
     */
    public void hit(Vec3 from, Character target) {
        Vec3 tp = target.getPosition();
        target.hit(damage, tp.x - from.x, tp.z - from.z, knockbackHorizontal, knockbackVertical);
        cooldownTimer = cooldown;
    }
}
