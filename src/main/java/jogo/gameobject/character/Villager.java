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

    private Zombie threat; // zombie de quem foge (escolhido em chooseTarget)
    private boolean killedByZombie = false; // true se morreu com um ataque de zombie (vira zombie villager)

    public Villager() {
        super("Villager", MAX_HEALTH);
    }

    // Foge do zombie mais próximo dentro da distância de fuga
    @Override
    public void chooseTarget(NpcQuery npcs, Character player) {
        threat = npcs.nearest(Zombie.class, position, FLEE_DIST * FLEE_DIST, z -> true);
    }

    public void markKilledByZombie() {
        this.killedByZombie = true;
    }

    public boolean wasKilledByZombie() {
        return killedByZombie;
    }

    // Se houver um zombie perto, foge dele; senão comporta-se como um aliado normal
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
        player.heal(HEAL);
        System.out.println("[Villager] Curou o jogador +" + HEAL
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
