package jogo.gameobject.character;

import jogo.framework.world.WorldQuery;
import jogo.interaction.InteractionContext;

/** Cão: vagueia até o jogador interagir com ele; depois segue o jogador e ataca zombies próximos. */
public class Dog extends Ally {

    private static final int ATTACK_DAMAGE = 15;
    private static final float ATTACK_RANGE = 1.6f;
    private static final float ATTACK_COOLDOWN = 0.8f;
    private static final float CHASE_SPEED = 7f;
    private static final float DETECT_DIST = 12f; // zombies a esta distância do jogador são atacados
    private static final float KNOCKBACK_H = 6f;
    private static final float KNOCKBACK_V = 3f;

    public enum Sound {
        NONE, BARK, ANGRY_BARK, CRY
    }

    private Sound pendingSound = Sound.NONE;
    private Zombie target; // zombie a atacar (definido pelo NpcAppState)
    private float cooldownTimer = 0f;

    public Dog() {
        super("Dog", 80);
    }

    public static float getDetectDist() {
        return DETECT_DIST;
    }

    public void setTarget(Zombie zombie) {
        this.target = zombie;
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

        float dx = target.getPosition().x - position.x;
        float dz = target.getPosition().z - position.z;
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

    // Tocar o som do cão
    public Sound consumeSound() {
        Sound sound = pendingSound;
        pendingSound = Sound.NONE;
        return sound;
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
}
