package jogo.voxel.blocks;

import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;
import jogo.inventory.Container;
import jogo.inventory.ContainerKind;
import jogo.config.BlockConfig;
import jogo.gameobject.item.CraftingTableItem;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolType;

public class CraftingTableBlockType extends BlocoInteragivel {

    public static final String CONTAINER_TITLE = "Mesa de Crafting";
    public static final int RESULT_SLOT = 9;

    public CraftingTableBlockType() {
        super("crafting_table", true);
    }

    @Override
    public InteractionResult interact(InteractionContext ctx) {
        if (ctx == null || ctx.world() == null || ctx.player() == null) {
            return InteractionResult.PASS;
        }
        // 9 slots para a grelha 3x3 (0..8) + 1 slot para o resultado (9)
        Container craftingContainer = ctx.world().getOrCreateContainer(ctx.pos(), ContainerKind.CRAFTING_TABLE, CONTAINER_TITLE, 10);
        ctx.player().openContainer(craftingContainer);
        return InteractionResult.CONSUME;
    }

    /** Ao partir a mesa de crafting, o jogador recebe um item de mesa de crafting. */
    @Override
    public Item createDrop() {
        return new CraftingTableItem();
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_WOOD; }

    @Override
    public ToolType getPreferredTool() { return ToolType.AXE; }
}