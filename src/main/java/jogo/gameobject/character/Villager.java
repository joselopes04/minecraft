package jogo.gameobject.character;

import static jogo.config.MobConfig.Npc.*;
import static jogo.config.MobConfig.Villager.*;

import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;
import jogo.interaction.InteractionContext;

/**
 * Villager: vagueia até o jogador interagir; depois segue-o. Cada interação cura o jogador.
 * Foge de zombies que se aproximem.
 */
public class Villager extends Ally {

    /** Zombie de quem foge (escolhido em chooseTarget). */
    private Zombie threat;
    /** true se morreu com um ataque de zombie (vira zombie villager). */
    private boolean killedByZombie = false;

    /** Cria um villager por domesticar. */
    public Villager() {
        super("Villager", MAX_HEALTH);
    }

    /**
     * Foge do zombie mais próximo dentro da distância de fuga.
     *
     * @param npcs procura de outros NPCs
     * @param player o jogador (não usado)
     */
    @Override
    public void chooseTarget(NpcQuery npcs, Character player) {
        threat = npcs.nearest(Zombie.class, position, FLEE_DIST * FLEE_DIST, z -> true);
    }

    /** Marca que este villager foi morto por um zombie (para dar lugar a um zombie villager). */
    public void markKilledByZombie() {
        this.killedByZombie = true;
    }

    /**
     * Diz se este villager foi morto por um zombie.
     *
     * @return true se deve virar zombie villager
     */
    public boolean wasKilledByZombie() {
        return killedByZombie;
    }

    /**
     * Se houver um zombie perto, foge dele; senão comporta-se como um aliado normal.
     *
     * @param timePerFrame tempo do frame, em segundos
     * @param player o jogador
     * @param world consulta da altura do terreno
     */
    @Override
    public void updateAI(float timePerFrame, Character player, WorldQuery world) {
        if (isDead()) return;

        if (threat == null || threat.isDead()) {
            threat = null;
            super.updateAI(timePerFrame, player, world);
            return;
        }

        if (updateKnockback(timePerFrame, world)) return;

        Vec3 tp = threat.getPosition();
        float dx = position.x - tp.x;
        float dz = position.z - tp.z;
        float dist = (float) Math.sqrt(dx * dx + dz * dz);
        if (dist < 0.0001f) {
            dx = 0f;
            dz = 1f;
            dist = 1f;
        }
        float baseAngle = (float) Math.atan2(dz / dist, dx / dist);
        float step = FLEE_SPEED * timePerFrame;

        for (float offset : FLEE_ANGLES) {
            float a = baseAngle + offset;
            if (moveTowards((float) Math.cos(a), (float) Math.sin(a), step, DEFAULT_MAX_JUMP, world)) {
                break;
            }
        }
        resetWanderingHere(); // quando deixar de fugir, vagueia a partir de onde parou
    }

    @Override
    protected void onInteract(InteractionContext ctx) {
        Player player = ctx.player();
        if (player == null || player.isDead()) return;
        player.heal(HEAL_AMOUNT);
        System.out.println("[Villager] Curou o jogador +" + HEAL_AMOUNT
                + " | Vida: " + player.getHealth() + "/" + player.getMaxHealth());
    }

    @Override
    public String getModelPath() {
        return "Models/villager.gltf";
    }

    /** {@inheritDoc} */
    @Override
    public NpcKind getKind() { return NpcKind.VILLAGER; }
}
