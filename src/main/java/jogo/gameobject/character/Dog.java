package jogo.gameobject.character;

import static jogo.config.MobConfig.Dog.*;

import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;
import jogo.interaction.InteractionContext;

/** Cão: vagueia até o jogador interagir com ele; depois segue o jogador e ataca zombies próximos. */
public class Dog extends Ally {

    private static final String BARK_SOUND = "Sounds/dog/bark.ogg";
    private static final String ANGRY_BARK_SOUND = "Sounds/dog/angryBark.ogg";
    private static final String CRY_SOUND = "Sounds/dog/cry.ogg";

    /** Ataque corpo a corpo do cão. */
    private final MeleeAttack melee = new MeleeAttack(ATTACK_DAMAGE, ATTACK_RANGE, ATTACK_COOLDOWN,
            KNOCKBACK_HORIZONTAL, KNOCKBACK_VERTICAL);
    /** Zombie a atacar (escolhido em chooseTarget). */
    private Zombie target;

    /** Cria um cão por domesticar. */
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
        melee.tick(timePerFrame);

        if (!isTamed() || target == null || target.isDead()) {
            target = null;
            super.updateAI(timePerFrame, player, world);
            return;
        }

        if (updateKnockback(timePerFrame, world)) return;

        float dist = distanceXZ(target);
        boolean reachable = canReach(target, dist, melee.getRange(), world);
        if (!reachable) {
            if (dist > 0f) chase(target, dist, CHASE_SPEED, timePerFrame, world);
            return;
        }

        Vec3 tp = target.getPosition();
        setHeading((float) Math.atan2(tp.x - position.x, tp.z - position.z));
        if (melee.canAttack(dist)) {
            melee.hit(position, target);
            playSound(ANGRY_BARK_SOUND);
        }
    }

    @Override
    protected void onInteract(InteractionContext ctx) {
        playSound(BARK_SOUND);
    }

    @Override
    protected void onStartFollowing() {
        playSound(BARK_SOUND);
    }

    @Override
    protected void onHit() {
        playSound(CRY_SOUND);
    }

    @Override
    public String getModelPath() {
        return "Models/wolf.gltf";
    }

    /** {@inheritDoc} */
    @Override
    public NpcKind getKind() { return NpcKind.DOG; }
}
