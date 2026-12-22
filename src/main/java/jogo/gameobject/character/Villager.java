package jogo.gameobject.character;

import jogo.WorldConfig;
import jogo.interaction.InteractionContext;

/** Villager: vagueia até o jogador interagir; depois segue-o. Cada interação cura o jogador. */
public class Villager extends Ally {

    public Villager() {
        super("Villager", 60);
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
