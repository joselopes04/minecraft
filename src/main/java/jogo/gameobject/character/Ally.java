package jogo.gameobject.character;

import static jogo.config.MobConfig.Npc.*;
import static jogo.config.MobConfig.Ally.*;

import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;
import jogo.interaction.Interactable;
import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;

/**
 * Aliado (villager, cão...): vagueia sozinho até o jogador interagir com ele; a partir daí segue o jogador.
 */
public abstract class Ally extends Npc implements Interactable {

    /** Ângulo (radianos) do lugar à volta do jogador onde este aliado fica, para não se juntarem todos no mesmo sítio. */
    private final float personalAngle = (float) (Math.random() * Math.PI * 2);
    /** Distância ao jogador a que este aliado pára. */
    private final float personalStopDist = STOP_DIST + (float) (Math.random() * 2.5f);

    /** Estado do comportamento do aliado. */
    public enum State {
        /** Parado. */
        IDLE,
        /** A vaguear. */
        WANDERING,
        /** A seguir o jogador. */
        FOLLOWING,
        /** Morto. */
        DEAD
    }

    /** Estado atual. */
    private State state = State.IDLE;
    /** true depois de o jogador interagir. */
    private boolean tamed = false;

    /**
     * Cria o aliado, ainda por domesticar.
     *
     * @param name nome do aliado
     * @param maxHealth vida máxima
     */
    protected Ally(String name, int maxHealth) {
        super(name, maxHealth);
    }

    /**
     * Devolve o estado atual do comportamento.
     *
     * @return o estado (parado, a vaguear, a seguir ou morto)
     */
    public State getState() {
        return state;
    }

    /**
     * Diz se o jogador já interagiu com este aliado.
     *
     * @return true se está domesticado (segue o jogador)
     */
    public boolean isTamed() {
        return tamed;
    }

    /**
     * Muda o estado de domesticado (usado ao carregar o save).
     *
     * @param tamed true se está domesticado
     */
    public void setTamed(boolean tamed) { this.tamed = tamed; }

    @Override
    protected void onDeath() {
        super.onDeath();
        state = State.DEAD;
    }

    /**
     * Interação: a primeira vez domestica; todas as vezes chama onInteract.
     *
     * @param ctx contexto da interação (jogador, mundo)
     * @return sempre CONSUME
     */
    @Override
    public InteractionResult interact(InteractionContext ctx) {
        if (isAlive()) {
            if (!tamed) {
                tamed = true;
                onTamed(ctx);
            }
            onInteract(ctx);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Comportamento: vagueia se não estiver domesticado, senão segue o jogador
     * (e é teletransportado para junto dele se ficar muito longe).
     *
     * @param timePerFrame tempo do frame, em segundos
     * @param player o jogador
     * @param world consulta da altura do terreno
     */
    @Override
    public void updateAI(float timePerFrame, Character player, WorldQuery world) {
        if (isDead()) return;
        if (updateKnockback(timePerFrame, world)) return;

        if (!tamed) {
            wander(timePerFrame, world);
            return;
        }

        Vec3 tp = player.getPosition();
        float followTargetX = tp.x + (float) Math.cos(personalAngle) * personalStopDist;
        float followTargetZ = tp.z + (float) Math.sin(personalAngle) * personalStopDist;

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
                onStartFollowing();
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
            wander(timePerFrame, world);
        }
    }

    private void wander(float timePerFrame, WorldQuery world) {
        boolean isWalking = updateWandering(timePerFrame, DEFAULT_WANDER_SPEED, DEFAULT_WANDER_RADIUS, world);
        state = isWalking ? State.WANDERING : State.IDLE;
    }

    private void teleportNear(float x, float z, WorldQuery world) {
        int ground = world.getGroundHeight((int) Math.floor(x), (int) Math.floor(z));
        if (ground >= 0) {
            position.set(x, ground + 1, z);
        }
    }

    /**
     * Chamado uma vez, quando o jogador interage pela primeira vez.
     *
     * @param ctx contexto da interação
     */
    protected void onTamed(InteractionContext ctx) {}

    /**
     * Chamado em cada interação (incluindo a primeira).
     *
     * @param ctx contexto da interação
     */
    protected void onInteract(InteractionContext ctx) {}

    /** Chamado quando começa a correr atrás do jogador. */
    protected void onStartFollowing() {}
}
