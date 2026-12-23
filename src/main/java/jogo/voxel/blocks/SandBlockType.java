package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import jogo.gameobject.item.ToolType;
import jogo.voxel.VoxelBlockType;

/** Bloco de areia: igual a um bloco sólido normal, mas cai quando não tem apoio. */
public class SandBlockType extends VoxelBlockType {
    /** Cria o tipo de bloco "sand". */
    public SandBlockType() {
        super("sand"); // textura: Textures/sand.png
    }

    @Override
    public boolean hasGravity() {
        return true;
    }

    /** Ao partir areia, o jogador recebe um item de areia. */
    @Override
    public Item createDrop() {
        return new SimpleItem(SimpleItemType.SAND);
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_SOFT; }

    @Override
    public ToolType getPreferredTool() { return ToolType.SHOVEL; }
}
