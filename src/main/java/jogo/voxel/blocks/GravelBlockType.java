package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;

public class GravelBlockType extends VoxelBlockType {
    public GravelBlockType() {
        super("gravel"); // Textures/gravel.png
    }

    @Override
    public boolean hasGravity() {
        return true;
    }
}
