package jogo.gameobject.character;

import jogo.framework.math.Vec3;

/**
 * Ataque corpo a corpo com cooldown, usado por composição em quem ataca (inimigos e cão).
 * Antes, Enemy e Dog repetiam esta lógica (#118).
 */
public class MeleeAttack implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    /** Dano de cada golpe. */
    private final int damage;
    /** Distância máxima (no plano XZ) a que acerta. */
    private final float range;
    /** Segundos entre golpes. */
    private final float cooldown;
    /** Velocidade horizontal do empurrão no alvo (m/s). */
    private final float knockbackHorizontal;
    /** Velocidade do saltinho do alvo (m/s). */
    private final float knockbackVertical;
    /** Segundos até poder voltar a atacar. */
    private float cooldownTimer = 0f;

    /**
     * Cria o ataque, pronto a usar (sem cooldown).
     *
     * @param damage             dano de cada golpe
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

    /**
     * Desconta o tempo do cooldown: chamar em cada frame.
     *
     * @param tpf tempo do frame, em segundos
     */
    public void tick(float tpf) {
        cooldownTimer = Math.max(0f, cooldownTimer - tpf);
    }

    /**
     * Devolve o alcance do ataque.
     *
     * @return distância máxima (no plano XZ) a que acerta
     */
    public float getRange() {
        return range;
    }

    /**
     * Diz se um alvo a esta distância está ao alcance.
     *
     * @param distance distância ao alvo (m)
     * @return true se o alvo está ao alcance
     */
    public boolean inRange(float distance) {
        return distance <= range;
    }

    /**
     * Diz se pode atacar agora um alvo a esta distância.
     *
     * @param distance distância ao alvo (m)
     * @return true se o alvo está ao alcance e o cooldown já acabou
     */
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
