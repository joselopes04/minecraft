package jogo.voxel.blocks;

import com.jme3.math.ColorRGBA;

public class WaterBlockType extends LiquidBlockType {
    public WaterBlockType() {
        // Procura por "Textures/Blocos/water.png" e aplica 75% de opacidade (semi-transparente)
        super("water", 0.75f, new ColorRGBA(0.05f, 0.25f, 0.85f, 0.40f));
    }
}