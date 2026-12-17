package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;

/**
 * Bloco sólido com partes transparentes (cacto, vidro...).
 * Os pixels do PNG com menos de 50% de opacidade não são desenhados:
 * isso é feito em VoxelBlockType.loadBlockMaterial para qualquer bloco com isOpaque() == false.
 */
public abstract class CutoutBlockType extends VoxelBlockType {

    protected CutoutBlockType(String name, boolean multiTexture) {
        super(name, multiTexture);
    }

    @Override
    public boolean isOpaque() {
        return false;
    }
}
