package jogo.voxel.blocks;

public class CactusBlockType extends CutoutBlockType {
    public CactusBlockType() {
        super("cactus", true); // cactus_top.png, cactus_side.png, cactus_bottom.png
    }

    @Override
    public float getSideInset() {
        return 1f / 16f; // 1 pixel, como no Minecraft
    }
}
