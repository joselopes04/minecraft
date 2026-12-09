package jogo.voxel.blocks;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import jogo.voxel.VoxelBlockType;

/**
 * Bloco sólido com partes transparentes (folhas, cacto, vidro...).
 * Os pixels do PNG com menos de 50% de opacidade não são desenhados.
 */
public abstract class CutoutBlockType extends VoxelBlockType {

    protected CutoutBlockType(String name, boolean multiTexture) {
        super(name, multiTexture);
    }

    @Override
    public boolean isOpaque() {
        return false;
    }

    @Override
    protected Material loadBlockMaterial(AssetManager assetManager, String texturePath) {
        Material m = super.loadBlockMaterial(assetManager, texturePath);
        if (m != null) {
            m.setFloat("AlphaDiscardThreshold", 0.5f);
        }
        return m;
    }
}
