package jogo.voxel.blocks;

import jogo.gameobject.item.FurnaceItem;
import jogo.gameobject.item.Item;
import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;
import jogo.inventory.Container;

/** Fornalha: contentor de 3 slots (input, combustível e resultado). */
public class FurnaceBlockType extends BlocoInteragivel {

    public static final String CONTAINER_TITLE = "Fornalha";
    public static final int INPUT_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int RESULT_SLOT = 2;
    public static final int SIZE = 3;

    private final Container container = new Container(CONTAINER_TITLE, SIZE);

    public FurnaceBlockType() {
        super("furnace", true);
    }

    @Override
    public InteractionResult interact(InteractionContext ctx) {
        if (ctx != null && ctx.player() != null) {
            ctx.player().openContainer(container);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    /** Ao partir a fornalha, o jogador recebe um item de fornalha. */
    @Override
    public Item createDrop() {
        return new FurnaceItem();
    }
}
