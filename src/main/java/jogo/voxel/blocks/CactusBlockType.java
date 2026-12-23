package jogo.voxel.blocks;

/** Cacto: bloco com partes transparentes e os lados um pouco recolhidos, como no Minecraft. */
public class CactusBlockType extends CutoutBlockType {
    /** Cria o tipo de bloco "cactus" (texturas de topo, lados e fundo). */
    public CactusBlockType() {
        super("cactus", true); // cactus_top.png, cactus_side.png, cactus_bottom.png
    }

    @Override
    public float getSideInset() {
        return 1f / 16f; // 1 pixel, como no Minecraft
    }
}
