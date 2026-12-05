package jogo.voxel.blocks;

import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;

/** Fornalha: por agora é só um bloco (cozinhar/derreter vem depois). */
public class FurnaceBlockType extends BlocoInteragivel {

    public FurnaceBlockType() {
        super("furnace", true);
    }

    @Override
    public InteractionResult interact(InteractionContext ctx) {
        // Ainda sem ecrã: PASS faz com que o E abra o inventário pessoal
        return InteractionResult.PASS;
    }
}
