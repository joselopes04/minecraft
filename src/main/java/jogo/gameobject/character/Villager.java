package jogo.gameobject.character;

import jogo.WorldConfig;
import jogo.framework.world.WorldQuery;
import jogo.interaction.InteractionContext;

/**
 * Villager: vagueia até o jogador interagir; depois segue-o. Cada interação cura o jogador.
 * Foge de zombies que se aproximem.
 */
public class Villager extends Ally {

    private static final float FLEE_DIST = 8f; // distância a que começa a fugir de um zombie
    private static final float FLEE_SPEED = 5f;
    // Desvios (em radianos) tentados se a direção oposta ao zombie estiver bloqueada
    private static final float[] FLEE_ANGLES = { 0f, 0.785f, -0.785f, 1.571f, -1.571f };

    private Zombie threat; // zombie de quem foge (definido pelo NpcAppState)

    public Villager() {
        super("Villager", 60);
    }

    public static float getFleeDist() {
        return FLEE_DIST;
    }

    public void setThreat(Zombie zombie) {
        this.threat = zombie;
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

        float dx = position.x - threat.getPosition().x;
        float dz = position.z - threat.getPosition().z;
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
        player.heal(WorldConfig.Spawning.VILLAGER_HEAL);
        System.out.println("[Villager] Curou o jogador +" + WorldConfig.Spawning.VILLAGER_HEAL
                + " | Vida: " + player.getHealth() + "/" + player.getMaxHealth());
    }
}
