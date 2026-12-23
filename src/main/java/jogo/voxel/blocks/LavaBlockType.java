package jogo.voxel.blocks;

import com.jme3.math.ColorRGBA;

/** Lava: líquido opaco que queima quem estiver dentro. */
public class LavaBlockType extends LiquidBlockType {
    /** Cria o tipo de bloco "lava", opaco e com filtro vermelho no ecrã. */
    public LavaBlockType() {
        super("lava", 1.0f, new ColorRGBA(0.90f, 0.10f, 0.02f, 0.60f)); // Textures/lava.png, opacidade total
    }
}
