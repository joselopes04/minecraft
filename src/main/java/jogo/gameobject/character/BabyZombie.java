package jogo.gameobject.character;

import static jogo.config.MobConfig.Npc.*;
import static jogo.config.MobConfig.BabyZombie.*;

import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;

/**
 * Baby Zombie: mais pequeno, rápido e fraco que o zombie normal, e com IA própria.
 * Aproxima-se em ziguezague (mais difícil de acertar) e, quando está perto, salta para cima da vítima.
 */
public class BabyZombie extends Zombie {

    /** Tempo de perseguição, para a fase do ziguezague. */
    private float zigzagTime = 0f;
    /** Tempo até poder voltar a saltar. */
    private float leapTimer = 0f;

    /** Cria um zombie bebé: mais fraco, mas ataca mais depressa. */
    public BabyZombie() {
        super("Baby Zombie", ATTACK_DAMAGE, ATTACK_COOLDOWN); // mais fraco, mas ataca mais depressa
    }

    /** {@inheritDoc} Também conta o tempo até poder voltar a saltar. */
    @Override
    protected void updateCooldown(float tpf) {
        super.updateCooldown(tpf);
        leapTimer = Math.max(0f, leapTimer - tpf);
    }

    /**
     * {@inheritDoc}
     * O baby zombie aproxima-se em ziguezague e, quando está a {@code LEAP_DIST} ou menos, salta para cima da vítima.
     * O salto é um knockback em si próprio, que o {@link #updateKnockback} já trata (arco, gravidade e paredes).
     */
    @Override
    protected void approach(float tpf, Character victim, float distance, WorldQuery world) {
        Vec3 tp = victim.getPosition();
        float dirX = (tp.x - position.x) / distance;
        float dirZ = (tp.z - position.z) / distance;

        if (distance <= LEAP_DIST && leapTimer <= 0f && hasLineOfSight(victim, world)) {
            // Com o atrito e^(-10t) do knockback, avança impulso/10 metros: ajusta-o para aterrar LEAP_STOP_SHORT antes da vítima
            float horizontal = Math.min(LEAP_HORIZONTAL, Math.max(0f, distance - LEAP_STOP_SHORT) * 10f);
            setHeading((float) Math.atan2(dirX, dirZ));
            applyKnockback(dirX, dirZ, horizontal, LEAP_VERTICAL);
            leapTimer = LEAP_COOLDOWN;
            return;
        }

        float step = Math.min(getChaseSpeed() * tpf, distance);
        if (distance > LEAP_DIST) {
            // Ziguezague: roda a direção para um lado e para o outro
            zigzagTime += tpf;
            float angle = ZIGZAG_ANGLE * (float) Math.sin(zigzagTime * ZIGZAG_FREQ);
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            float zx = dirX * cos - dirZ * sin;
            float zz = dirX * sin + dirZ * cos;
            if (moveTowards(zx, zz, step, DEFAULT_MAX_JUMP, world))
                return;
        }
        moveTowards(dirX, dirZ, step, DEFAULT_MAX_JUMP, world); // perto (ou parede no ziguezague): em linha reta
    }

    @Override
    protected float getChaseSpeed() {
        return CHASE_SPEED;
    }

    @Override
    protected float getWanderSpeed() {
        return super.getWanderSpeed() * 1.5f;
    }

    @Override
    public float getCollisionRadius() {
        return 0.25f;
    }

    @Override
    public String getModelPath() {
        return "Models/babyZombie.gltf";
    }

    /** {@inheritDoc} Redefine o de Zombie, senão o save recriava-o como zombie adulto. */
    @Override
    public NpcKind getKind() { return NpcKind.BABY_ZOMBIE; }

}
