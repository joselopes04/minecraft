package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import jogo.gameobject.item.ToolType;
import jogo.voxel.VoxelBlockType;

public class DirtBlockType extends VoxelBlockType {
    public DirtBlockType() {
        super("dirt");
    }

    /** Ao partir terra, o jogador recebe um item de terra. */
    @Override
    public Item createDrop() {
        return new SimpleItem(SimpleItemType.DIRT);
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_SOFT; }

    @Override
    public ToolType getPreferredTool() { return ToolType.SHOVEL; }
}