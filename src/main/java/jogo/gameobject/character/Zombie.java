package jogo.gameobject.character;

import jogo.framework.world.WorldQuery;

public class Zombie extends Enemy {

    private static final int MAX_HEALTH = 100;
    private static final int ATTACK_DAMAGE = 10;
    private static final float ATTACK_RANGE = 1.6f;
    private static final float ATTACK_COOLDOWN = 1f;

    private static final float DETECT_DIST = 150f; // distância a que começa a perseguir
    private static final float LOSE_DIST = 200f; // distância a que desiste da perseguição
    private static final float CHASE_SPEED = 3f;
    private static final float MIN_GROAN_INTERVAL = 3.0f;
    private static final float MAX_GROAN_INTERVAL = 12.0f;

    private static final float ALLY_DETECT_DIST = 10f; // distância a que um aliado (villager ou cão domado) passa a ser alvo

    private float groanTimer = randomGroanInterval();
    private Character target; // alvo alternativo ao jogador (villager ou cão domado), definido pelo NpcAppState

    public static float getAllyDetectDist() {
        return ALLY_DETECT_DIST;
    }

    // Define um alvo que não o jogador (null = atacar o jogador)
    public void setTarget(Character target) {
        this.target = target;
    }

    public enum Sound {
        NONE, GROAN, ATTACK
    }

    public enum State {
        IDLE, WANDERING, CHASING, ATTACKING, DEAD
    }

    private Sound pendingSound = Sound.NONE;
    private State state = State.IDLE;

    public Zombie() {
        this("Zombie");
    }

    protected Zombie(String name) {
        super(name, MAX_HEALTH, ATTACK_DAMAGE, ATTACK_RANGE, ATTACK_COOLDOWN);
    }

    public State getState() {
        return state;
    }

    // Devolve o som pendente e limpa-o, para a camada de rendering/áudio o tocar.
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

    private static float randomGroanInterval() {
        return MIN_GROAN_INTERVAL + (float) (Math.random() * (MAX_GROAN_INTERVAL - MIN_GROAN_INTERVAL));
    }

    @Override
    public void updateAI(float tpf, Character player, WorldQuery world) {
        if (isDead())
            return;

        groanTimer -= tpf;
        if (groanTimer <= 0f) {
            if (pendingSound == Sound.NONE) {
                pendingSound = Sound.GROAN;
            }
            groanTimer = randomGroanInterval();
        }

        if (updateKnockback(tpf, world))
            return;
        updateCooldown(tpf);

        Character victim = (target != null && target.isAlive()) ? target : player;
        float distance = distanceTo(victim);
        boolean alreadyChasing = state == State.CHASING || state == State.ATTACKING;
        boolean shouldChase = alreadyChasing ? distance <= LOSE_DIST : distance <= DETECT_DIST;

        if (shouldChase) {
            chase(tpf, victim, world, distance);
        } else {
            if (alreadyChasing) {
                resetWanderingHere(); // perdeu o jogador: recomeça a vaguear aqui
            }
            wander(tpf, world);
        }
    }

    private void chase(float tpf, Character player, WorldQuery world, float distance) {
        if (state != State.CHASING && state != State.ATTACKING) {
            pendingSound = Sound.GROAN;
        }

        float dx = player.getPosition().x - position.x;
        float dz = player.getPosition().z - position.z;

        if (distance <= getAttackRange()) {
            state = State.ATTACKING;
            setHeading((float) Math.atan2(dx, dz));
            if (canAttack(distance)) {
                attack(player);
                pendingSound = Sound.ATTACK;
            }
            return;
        }

        state = State.CHASING;
        if (distance > 0f) {
            float step = Math.min(getChaseSpeed() * tpf, distance);
            moveTowards(dx / distance, dz / distance, step, DEFAULT_MAX_JUMP, world);
        }
    }

    private void wander(float tpf, WorldQuery world) {
        boolean walking = updateWandering(tpf, getWanderSpeed(), DEFAULT_WANDER_RADIUS, world);
        state = walking ? State.WANDERING : State.IDLE;
    }

    // Distância horizontal (no plano XZ) até outra personagem.
    private float distanceTo(Character other) {
        float dx = other.getPosition().x - position.x;
        float dz = other.getPosition().z - position.z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    protected float getChaseSpeed() {
        return CHASE_SPEED;
    }

    // Velocidade a vaguear
    protected float getWanderSpeed() {
        return DEFAULT_WANDER_SPEED;
    }

    public String getModelPath() {
        return "Models/zombie.gltf";
    }
}