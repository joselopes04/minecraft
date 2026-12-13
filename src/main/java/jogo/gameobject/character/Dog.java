package jogo.gameobject.character;

import jogo.framework.world.WorldQuery;
import jogo.interaction.Interactable;
import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;

/** Friendly dog that follows the player and wanders around when idle. */
public class Dog extends Ally implements Interactable {

    private static final float FOLLOW_SPEED = 6.5f;
    private static final float START_FOLLOW_DIST = 10f;
    private static final float STOP_DIST = 2f;
    private static final float TELEPORT_DIST = 40f;

    private final float personalAngle = (float) (Math.random() * Math.PI * 2);
    private final float personalStopDist = STOP_DIST + (float) (Math.random() * 2.5f);

    public enum Sound {
        NONE, BARK, ANGRY_BARK, CRY
    }

    public enum State {
        IDLE, WANDERING, FOLLOWING, DEAD
    }

    private Sound pendingSound = Sound.NONE;
    private State state = State.IDLE;

    public Dog() {
        super("Dog", 80);
    }

    public State getState() {
        return state;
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
        state = State.DEAD;
        pendingSound = Sound.NONE;
    }

    // Interação
    @Override
    public InteractionResult interact(InteractionContext context) {
        if (isAlive()) {
            pendingSound = Sound.BARK;
        }
        return InteractionResult.CONSUME;
    }

    // Comportamento do cão
    public void updateAI(float timePerFrame, Character player, WorldQuery world) {
        if (isDead()) return;
        if (updateKnockback(timePerFrame, world)) return;

        float followTargetX = player.getPosition().x + (float) Math.cos(personalAngle) * personalStopDist;
        float followTargetZ = player.getPosition().z + (float) Math.sin(personalAngle) * personalStopDist;

        float deltaX = followTargetX - position.x;
        float deltaZ = followTargetZ - position.z;
        float distanceToPlayerTarget = (float) Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);

        // Teletransporte caso o jogador esteja longe
        if (distanceToPlayerTarget > TELEPORT_DIST) {
            teleportNear(followTargetX, followTargetZ, world);
            resetWanderingHere();
            state = State.IDLE;
            return;
        }

        // Decide se deve seguir o jogador ou vaguear
        if (distanceToPlayerTarget > START_FOLLOW_DIST) {
            if (state != State.FOLLOWING) {
                pendingSound = Sound.BARK;
            }
            state = State.FOLLOWING;
        } else if (state == State.FOLLOWING && distanceToPlayerTarget <= STOP_DIST) {
            state = State.IDLE;
            resetWanderingHere();
        }

        // Executa o comportamento
        if (state == State.FOLLOWING) {
            float step = Math.min(FOLLOW_SPEED * timePerFrame, distanceToPlayerTarget);
            moveTowards(deltaX / distanceToPlayerTarget, deltaZ / distanceToPlayerTarget, step, DEFAULT_MAX_JUMP,
                    world);
        } else {
            boolean isWalking = updateWandering(timePerFrame, DEFAULT_WANDER_SPEED, DEFAULT_WANDER_RADIUS, world);
            state = isWalking ? State.WANDERING : State.IDLE;
        }
    }

    public void hit(int damage, float dirX, float dirZ) {
        takeDamage(damage);
        if (!isAlive()) { return; }
            pendingSound = Sound.CRY;
            applyKnockback(dirX, dirZ, 8f, 4.5f);
        }

    private void teleportNear(float x, float z, WorldQuery world) {
        int ground = world.getGroundHeight((int) Math.floor(x), (int) Math.floor(z));
        if (ground >= 0) {
            position.set(x, ground + 1, z);
        }
    }
}