package jogo.voxel.blocks;

import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import com.jme3.asset.AssetManager;
import com.jme3.material.Material;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolMaterial;
import jogo.gameobject.item.ToolType;
import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;
import jogo.inventory.FurnaceContainer;
import jogo.voxel.MeshBuilder;

/**
 * Fornalha: contentor de 3 slots (input, combustível e resultado).
 * Acesa e apagada são dois blocos com ids diferentes que só variam na textura da frente;
 * é o VoxelWorld que troca um pelo outro.
 */
public class FurnaceBlockType extends BlocoInteragivel {

    /** Título da janela da fornalha. */
    public static final String CONTAINER_TITLE = "Fornalha";
    /** Slot do item a fundir. */
    public static final int INPUT_SLOT = 0;
    /** Slot do combustível. */
    public static final int FUEL_SLOT = 1;
    /** Slot do resultado. */
    public static final int RESULT_SLOT = 2;
    /** Número de slots da fornalha. */
    public static final int SLOT_COUNT = 3;

    private static final String LIT_FRONT_TEXTURE = "Textures/Blocos/furnace_front_lit.png";

    private final boolean lit;

    /**
     * Cria o tipo de bloco da fornalha.
     *
     * @param lit true para a fornalha acesa (muda só a textura da frente)
     */
    public FurnaceBlockType(boolean lit) {
        super("furnace", true);
        this.lit = lit;
    }

    @Override
    public Material getMaterial(AssetManager assetManager, MeshBuilder.Face face) {
        if (lit && face == MeshBuilder.Face.PZ) return cachedMaterial(assetManager, LIT_FRONT_TEXTURE);
        return super.getMaterial(assetManager, face);
    }

    @Override
    public InteractionResult interact(InteractionContext ctx) {
        if (ctx != null && ctx.world() != null && ctx.player() != null) {
            ctx.player().openContainer(ctx.world().getOrCreateContainer(ctx.pos(), FurnaceContainer::new));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    /** Ao partir a fornalha, o jogador recebe um item de fornalha. */
    @Override
    public Item createDrop() {
        return new SimpleItem(SimpleItemType.FURNACE);
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_STONE; }

    @Override
    public ToolType getPreferredTool() { return ToolType.PICKAXE; }

    @Override
    public int getRequiredTier() { return ToolMaterial.WOOD.miningTier(); }
}
