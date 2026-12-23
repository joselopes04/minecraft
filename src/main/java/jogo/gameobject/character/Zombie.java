package jogo.gameobject.character;

import static jogo.config.MobConfig.Npc.*;
import static jogo.config.MobConfig.Zombie.*;

import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;

public class Zombie extends Enemy {

    private float groanTimer = randomGroanInterval();
    private Character target; // alvo alternativo ao jogador (villager ou cão domado), escolhido em chooseTarget

    // Ataca o aliado mais próximo (villager ou cão domado) se estiver mais perto do que o jogador;
    // senão target fica null e ataca o jogador
    @Override
    public void chooseTarget(NpcQuery npcs, Character player) {
        float maxDistSq = Math.min(ALLY_DETECT_DIST * ALLY_DETECT_DIST,
                player.getPosition().distSqXZ(position));
        target = npcs.nearest(Ally.class, position, maxDistSq,
                a -> a instanceof Villager || (a instanceof Dog && a.isTamed()));
    }

    private enum Sound {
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
        this(name, ATTACK_DAMAGE, ATTACK_COOLDOWN);
    }

    // Para subclasses com stats de ataque próprios (ex. BabyZombie).
    // Os campos static não são polimórficos, por isso os valores têm de vir pelo construtor.
    protected Zombie(String name, int attackDamage, float attackCooldown) {
        super(name, MAX_HEALTH, attackDamage, ATTACK_RANGE, attackCooldown);
    }

    public State getState() {
        return state;
    }

    // Devolve o som pendente e limpa-o, para a camada de rendering/áudio o tocar.
    @Override
    public String consumeSoundPath() {
        if (isDead()) return null;
        Sound sound = pendingSound;
        pendingSound = Sound.NONE;
        return switch (sound) {
            case GROAN -> "Sounds/zombie/groan.ogg";
            case ATTACK -> "Sounds/zombie/attack.ogg";
            default -> null;
        };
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

        Vec3 tp = player.getPosition();
        float dx = tp.x - position.x;
        float dz = tp.z - position.z;

        if (distance <= getAttackRange()) {
            state = State.ATTACKING;
            setHeading((float) Math.atan2(dx, dz));
            if (canAttack(distance)) {
                attack(player);
                pendingSound = Sound.ATTACK;
                if (player instanceof Villager villager && villager.isDead()) {
                    villager.markKilledByZombie(); // o NpcAppState transforma-o num zombie villager
                }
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
        Vec3 tp = other.getPosition();
        float dx = tp.x - position.x;
        float dz = tp.z - position.z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    protected float getChaseSpeed() {
        return CHASE_SPEED;
    }

    // Velocidade a vaguear
    protected float getWanderSpeed() {
        return DEFAULT_WANDER_SPEED;
    }

    @Override
    public String getModelPath() {
        return "Models/zombie.gltf";
    }

    /** {@inheritDoc} As subclasses (BabyZombie, ZombieVillager) redefinem-no. */
    @Override
    public NpcKind getKind() { return NpcKind.ZOMBIE; }
}