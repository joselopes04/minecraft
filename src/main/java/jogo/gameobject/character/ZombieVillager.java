package jogo.gameobject.character;

import jogo.framework.world.WorldQuery;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SimpleItemType;
import jogo.interaction.Interactable;
import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;

/**
 * Zombie Villager: igual ao zombie, só muda o modelo. Nasce quando um villager é morto por um zombie.
 * Interagir com ele com um diamante na mão gasta o diamante e volta a torná-lo villager.
 */
public class ZombieVillager extends Zombie implements Interactable {

    /** true quando o jogador lhe deu um diamante (o NpcAppState troca-o por um Villager). */
    private boolean cured = false;

    /** Cria um zombie villager. */
    public ZombieVillager() {
        super("Zombie Villager");
    }

    /**
     * Diz se o jogador já o curou com um diamante.
     *
     * @return true se deve ser trocado por um villager
     */
    public boolean isCured() {
        return cured;
    }

    /**
     * Com um diamante na mão, gasta-o e marca o zombie villager como curado.
     *
     * @param ctx contexto da interação (jogador, mundo, posição)
     * @return {@code CONSUME} se foi curado; {@code PASS} caso contrário
     */
    @Override
    public InteractionResult interact(InteractionContext ctx) {
        Player player = ctx.player();
        if (isDead() || cured || player == null) return InteractionResult.PASS;

        Item held = player.getSelectedItem();
        if (!SimpleItemType.isAnyOf(held, SimpleItemType.DIAMOND)) return InteractionResult.PASS; // isAnyOf() com null dá false

        held.addQuantity(-1);
        if (held.getQuantity() <= 0) {
            player.getHotbar().setItem(player.getSelectedSlot(), null);
        }
        cured = true;
        System.out.println("[Zombie Villager] Curado com um diamante!");
        return InteractionResult.CONSUME;
    }

    @Override
    public void updateAI(float tpf, Character player, WorldQuery world) {
        if (cured) return; // fica parado até ser trocado por um villager
        super.updateAI(tpf, player, world);
    }

    @Override
    public String getModelPath() {
        return "Models/zombie_villager.gltf";
    }

    /** {@inheritDoc} Redefine o de Zombie, senão o save recriava-o como zombie normal. */
    @Override
    public NpcKind getKind() { return NpcKind.ZOMBIE_VILLAGER; }
}
