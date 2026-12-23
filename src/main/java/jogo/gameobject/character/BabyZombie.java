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

    private float zigzagTime = 0f; // tempo de perseguição, para a fase do ziguezague
    private float leapTimer = 0f;  // tempo até poder voltar a saltar

    public BabyZombie() {
        super("Baby Zombie", ATTACK_DAMAGE, ATTACK_COOLDOWN); // mais fraco, mas ataca mais depressa
    }

    @Override
    public void updateAI(float tpf, Character player, WorldQuery world) {
        if (isDead())
            return;

        tickGroan(tpf);
        if (updateKnockback(tpf, world)) // inclui o arco do salto
            return;
        updateCooldown(tpf);
        leapTimer = Math.max(0f, leapTimer - tpf);

        Character victim = currentVictim(player);
        float distance = distanceTo(victim);
        if (!shouldChase(distance)) {
            zigzagTime = 0f;
            giveUpAndWander(tpf, world);
            return;
        }

        startChasing();
        if (attackIfInRange(victim, distance))
            return;

        setChasing();
        if (distance <= 0f)
            return;
        Vec3 tp = victim.getPosition();
        float dirX = (tp.x - position.x) / distance;
        float dirZ = (tp.z - position.z) / distance;

        if (distance <= LEAP_DIST && leapTimer <= 0f) {
            // Salta para a vítima: o knockback em si próprio já trata do arco, da gravidade e das paredes
            setHeading((float) Math.atan2(dirX, dirZ));
            applyKnockback(dirX, dirZ, LEAP_HORIZONTAL, LEAP_VERTICAL);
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
