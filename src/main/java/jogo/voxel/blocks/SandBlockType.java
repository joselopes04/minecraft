package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;

/** Bloco de areia: igual a um bloco sólido normal, mas cai quando não tem apoio. */
public class SandBlockType extends VoxelBlockType {
    public SandBlockType() {
        super("sand"); // textura: Textures/sand.png
    }

    @Override
    public boolean hasGravity() {
        return true;
    }
}
