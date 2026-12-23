package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import jogo.gameobject.item.ToolType;
import jogo.voxel.VoxelBlockType;

/** Bloco de neve: bloco sólido normal. */
public class SnowBlockType extends VoxelBlockType {
    /** Cria o tipo de bloco "snow". */
    public SnowBlockType() {
        super("snow"); // textura: Textures/Blocos/snow.png
    }

    /** Ao partir neve, o jogador recebe um item de neve. */
    @Override
    public Item createDrop() {
        return new SimpleItem(SimpleItemType.SNOW);
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_SOFT; }

    @Override
    public ToolType getPreferredTool() { return ToolType.SHOVEL; }
}
