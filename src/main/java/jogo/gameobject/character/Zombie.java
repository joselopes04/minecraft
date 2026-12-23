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

    /**
     * {@inheritDoc}
     * O algoritmo é fixo (Template Method): gemer, sofrer knockback, escolher a vítima, perseguir ou vaguear
     * e atacar quando está ao alcance. Só a forma de se aproximar varia: ver {@link #approach}.
     */
    @Override
    public void updateAI(float tpf, Character player, WorldQuery world) {
        if (isDead())
            return;

        tickGroan(tpf);
        if (updateKnockback(tpf, world))
            return;
        updateCooldown(tpf);

        Character victim = currentVictim(player);
        float distance = distanceTo(victim);
        if (!shouldChase(distance)) {
            giveUpAndWander(tpf, world);
            return;
        }

        startChasing();
        if (attackIfInRange(victim, distance))
            return;

        state = State.CHASING;
        if (distance > 0f) {
            approach(tpf, victim, distance, world);
        }
    }

    /**
     * Gancho do Template Method: como o zombie se aproxima da vítima quando ainda não está ao alcance.
     * O zombie normal anda em linha reta; as subclasses (ex.: {@link BabyZombie}) podem redefini-lo.
     *
     * @param tpf      tempo do frame, em segundos
     * @param victim   personagem que está a perseguir
     * @param distance distância horizontal até à vítima (sempre maior que 0 e que o alcance de ataque)
     * @param world    terreno, para respeitar a altura do chão e o limite de salto
     */
    protected void approach(float tpf, Character victim, float distance, WorldQuery world) {
        Vec3 tp = victim.getPosition();
        float step = Math.min(getChaseSpeed() * tpf, distance);
        moveTowards((tp.x - position.x) / distance, (tp.z - position.z) / distance, step, DEFAULT_MAX_JUMP, world);
    }

    /**
     * Conta o tempo até ao próximo gemido e marca o som quando chega a 0.
     *
     * @param tpf tempo do frame, em segundos
     */
    private void tickGroan(float tpf) {
        groanTimer -= tpf;
        if (groanTimer <= 0f) {
            if (pendingSound == Sound.NONE) {
                pendingSound = Sound.GROAN;
            }
            groanTimer = randomGroanInterval();
        }
    }

    /**
     * Vítima a perseguir neste frame.
     *
     * @param player o jogador
     * @return o aliado escolhido em {@link #chooseTarget}, se ainda estiver vivo; senão o jogador
     */
    private Character currentVictim(Character player) {
        return (target != null && target.isAlive()) ? target : player;
    }

    private boolean isChasing() {
        return state == State.CHASING || state == State.ATTACKING;
    }

    /**
     * Decide se persegue a vítima, com histerese: começa a {@code DETECT_DIST}, mas só desiste a {@code LOSE_DIST}.
     *
     * @param distance distância horizontal até à vítima
     * @return {@code true} se deve perseguir
     */
    private boolean shouldChase(float distance) {
        return isChasing() ? distance <= LOSE_DIST : distance <= DETECT_DIST;
    }

    /** Geme ao avistar a vítima (só no início da perseguição). */
    private void startChasing() {
        if (!isChasing()) {
            pendingSound = Sound.GROAN;
        }
    }

    /**
     * Se a vítima estiver ao alcance, vira-se para ela e ataca (quando o cooldown deixa).
     *
     * @param victim   personagem a atacar
     * @param distance distância horizontal até ela
     * @return {@code true} se a vítima está ao alcance (atacando ou à espera do cooldown); {@code false} se ainda tem de se aproximar
     */
    private boolean attackIfInRange(Character victim, float distance) {
        if (distance > getAttackRange()) return false;

        state = State.ATTACKING;
        Vec3 tp = victim.getPosition();
        setHeading((float) Math.atan2(tp.x - position.x, tp.z - position.z));
        if (canAttack(distance)) {
            attack(victim);
            pendingSound = Sound.ATTACK;
            if (victim instanceof Villager villager && villager.isDead()) {
                villager.markKilledByZombie(); // o NpcAppState transforma-o num zombie villager
            }
        }
        return true;
    }

    /**
     * Perdeu a vítima (ou ainda não a viu): vagueia.
     *
     * @param tpf   tempo do frame, em segundos
     * @param world terreno onde vagueia
     */
    private void giveUpAndWander(float tpf, WorldQuery world) {
        if (isChasing()) {
            resetWanderingHere(); // perdeu o jogador: recomeça a vaguear aqui
        }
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