package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.voxel.VoxelBlockType;
import jogo.gameobject.item.DirtItem;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolType;

public class DirtBlockType extends VoxelBlockType {
    public DirtBlockType() {
        super("dirt");
    }

    /** Ao partir terra, o jogador recebe um item de terra. */
    @Override
    public Item createDrop() {
        return new DirtItem();
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_SOFT; }

    @Override
    public ToolType getPreferredTool() { return ToolType.SHOVEL; }
}