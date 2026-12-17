package jogo.voxel.blocks;

import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;

/** Baú: guarda 27 itens, por posição no mundo. */
public class ChestBlockType extends BlocoInteragivel {

    public static final int SLOTS = 27;

    public ChestBlockType() {
        super("chest", true);
    }

    @Override
    public InteractionResult interact(InteractionContext ctx) {
        if (ctx.player() == null) return InteractionResult.PASS;
        ctx.player().openContainer(ctx.world().getOrCreateContainer(ctx.pos(), "Baú", SLOTS));
        return InteractionResult.CONSUME;
    }
}
