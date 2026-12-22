package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.ToolType;
import jogo.voxel.VoxelBlockType;

public class WoodBlockType extends VoxelBlockType {
    public WoodBlockType() {
        super("wood");
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_WOOD; }

    @Override
    public ToolType getPreferredTool() { return ToolType.AXE; }
}