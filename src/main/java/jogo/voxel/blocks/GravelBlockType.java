package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.ToolType;
import jogo.voxel.VoxelBlockType;

public class GravelBlockType extends VoxelBlockType {
    public GravelBlockType() {
        super("gravel"); // Textures/gravel.png
    }

    @Override
    public boolean hasGravity() {
        return true;
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_SOFT; }

    @Override
    public ToolType getPreferredTool() { return ToolType.SHOVEL; }
}
