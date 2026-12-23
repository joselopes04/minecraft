package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import jogo.gameobject.item.ToolType;
import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;
import jogo.inventory.ContainerKind;

/** Baú: guarda 27 itens, por posição no mundo. */
public class ChestBlockType extends BlocoInteragivel {

    /** Número de slots de cada baú. */
    public static final int SLOTS = 27;

    /** Cria o tipo de bloco "chest" (uma textura por face). */
    public ChestBlockType() {
        super("chest", true);
    }

    @Override
    public InteractionResult interact(InteractionContext ctx) {
        if (ctx.player() == null) return InteractionResult.PASS;
        ctx.player().openContainer(ctx.world().getOrCreateContainer(ctx.pos(), ContainerKind.CHEST, "Baú", SLOTS));
        return InteractionResult.CONSUME;
    }

    /** Ao partir o baú, o jogador recebe um item de baú. */
    @Override
    public Item createDrop() {
        return new SimpleItem(SimpleItemType.CHEST);
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_WOOD; }

    @Override
    public ToolType getPreferredTool() { return ToolType.AXE; }
}
