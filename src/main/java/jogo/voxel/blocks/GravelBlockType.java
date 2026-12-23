package jogo.voxel.blocks;

import jogo.config.BlockConfig;
import jogo.gameobject.item.ToolType;
import jogo.voxel.VoxelBlockType;

/** Gravilha: bloco mole que cai quando não tem apoio. */
public class GravelBlockType extends VoxelBlockType {
    /** Cria o tipo de bloco "gravel". */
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
