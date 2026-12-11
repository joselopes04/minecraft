package jogo.voxel.blocks;

import jogo.voxel.WoodType;

public class LeavesBlockType extends CutoutBlockType {
    public LeavesBlockType(WoodType wood) {
        super(wood.id() + "_leaves", false); // ex. birch_leaves.png (fundo transparente)
    }
}
