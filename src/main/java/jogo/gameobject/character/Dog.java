package jogo.gameobject.character;

import static jogo.config.MobConfig.Npc.*;
import static jogo.config.MobConfig.Dog.*;

import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;
import jogo.interaction.InteractionContext;

/** Cão: vagueia até o jogador interagir com ele; depois segue o jogador e ataca zombies próximos. */
public class Dog extends Ally {

    private enum Sound {
        NONE, BARK, ANGRY_BARK, CRY
    }

    private Sound pendingSound = Sound.NONE;
    private Zombie target; // zombie a atacar (escolhido em chooseTarget)
    private float cooldownTimer = 0f;

    public Dog() {
        super("Dog", MAX_HEALTH);
    }

    // Só o cão domado escolhe alvo: o zombie mais próximo dele, entre os que estão perto do jogador
    @Override
    public void chooseTarget(NpcQuery npcs, Character player) {
        if (!isTamed()) return;
        Vec3 p = player.getPosition();
        target = npcs.nearest(Zombie.class, position, Float.MAX_VALUE,
                z -> z.getPosition().distSqXZ(p) <= DETECT_DIST * DETECT_DIST);
    }

    // Se estiver domado e tiver um zombie como alvo, ataca-o; senão comporta-se como um aliado normal
    @Override
    public void updateAI(float timePerFrame, Character player, WorldQuery world) {
        if (isDead()) return;
        cooldownTimer = Math.max(0f, cooldownTimer - timePerFrame);

        if (!isTamed() || target == null || target.isDead()) {
            target = null;
            super.updateAI(timePerFrame, player, world);
            return;
        }

        if (updateKnockback(timePerFrame, world)) return;

        Vec3 tp = target.getPosition();
        float dx = tp.x - position.x;
        float dz = tp.z - position.z;
        float dist = (float) Math.sqrt(dx * dx + dz * dz);

        if (dist > ATTACK_RANGE) {
            float step = Math.min(CHASE_SPEED * timePerFrame, dist);
            moveTowards(dx / dist, dz / dist, step, DEFAULT_MAX_JUMP, world);
            return;
        }

        setHeading((float) Math.atan2(dx, dz));
        if (cooldownTimer <= 0f) {
            target.hit(ATTACK_DAMAGE, dx, dz, KNOCKBACK_H, KNOCKBACK_V);
            pendingSound = Sound.ANGRY_BARK;
            cooldownTimer = ATTACK_COOLDOWN;
        }
    }

    // Devolve o som pendente do cão e limpa-o
    @Override
    public String consumeSoundPath() {
        if (isDead()) return null;
        Sound sound = pendingSound;
        pendingSound = Sound.NONE;
        return switch (sound) {
            case BARK -> "Sounds/dog/bark.ogg";
            case ANGRY_BARK -> "Sounds/dog/angryBark.ogg";
            case CRY -> "Sounds/dog/cry.ogg";
            default -> null;
        };
    }

    @Override
    protected void onDeath() {
        super.onDeath();
        pendingSound = Sound.NONE;
    }

    @Override
    protected void onInteract(InteractionContext ctx) {
        pendingSound = Sound.BARK;
    }

    @Override
    protected void onStartFollowing() {
        pendingSound = Sound.BARK;
    }

    @Override
    protected void onHit() {
        pendingSound = Sound.CRY;
    }

    @Override
    public String getModelPath() {
        return "Models/wolf.gltf";
    }

    /** {@inheritDoc} */
    @Override
    public NpcKind getKind() { return NpcKind.DOG; }
}
