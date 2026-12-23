package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.ToolType;
import jogo.voxel.VoxelBlockType;

/** Bloco de madeira genérico; parte-se melhor com o machado. */
public class WoodBlockType extends VoxelBlockType {
    /** Cria o tipo de bloco "wood". */
    public WoodBlockType() {
        super("wood");
    }

    @Override
    public int getHardness() { return BlockConfig.Mining.CLICKS_WOOD; }

    @Override
    public ToolType getPreferredTool() { return ToolType.AXE; }
}