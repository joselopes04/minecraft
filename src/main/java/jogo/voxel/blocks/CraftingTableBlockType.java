package jogo.voxel.blocks;

import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;

/** Mesa de Crafting: por agora é só um bloco (o ecrã de crafting vem depois). */
public class CraftingTableBlockType extends BlocoInteragivel {

    public CraftingTableBlockType() {
        super("crafting_table", true);
    }

    @Override
    public InteractionResult interact(InteractionContext ctx) {
        // Ainda sem ecrã: PASS faz com que o E abra o inventário pessoal, como acontece hoje
        return InteractionResult.PASS;
    }
}
