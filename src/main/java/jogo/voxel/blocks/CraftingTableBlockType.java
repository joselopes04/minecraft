package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import jogo.gameobject.item.ToolType;
import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;
import jogo.inventory.Container;
import jogo.inventory.ContainerKind;

/** Mesa de crafting: ao interagir abre uma grelha 3x3 de crafting e o slot do resultado. */
public class CraftingTableBlockType extends BlocoInteragivel {

    /** Título da janela da mesa. */
    public static final String CONTAINER_TITLE = "Mesa de Crafting";
    /** Slot do resultado (os slots 0..8 são a grelha 3x3). */
    public static final int RESULT_SLOT = 9;

    /** Cria o tipo de bloco "crafting_table" (uma textura por face). */
    public CraftingTableBlockType() {
        super("crafting_table", true);
    }

    /**
     * Abre a mesa de crafting desta posição para o jogador.
     *
     * @param ctx contexto da interação (mundo, posição, jogador)
     * @return CONSUME se abriu; PASS se faltar o mundo ou o jogador
     */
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
        return new SimpleItem(SimpleItemType.CRAFTING_TABLE);
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_WOOD; }

    @Override
    public ToolType getPreferredTool() { return ToolType.AXE; }
}