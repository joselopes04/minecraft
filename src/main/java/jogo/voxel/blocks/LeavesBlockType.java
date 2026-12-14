package jogo.voxel.blocks;

import jogo.voxel.Wood;
import jogo.voxel.WoodPart;

public class LeavesBlockType extends CutoutBlockType implements WoodBlock {
    private final Wood wood;

    public LeavesBlockType(Wood wood) {
        super(wood.id() + "_leaves", false); // ex. birch_leaves.png (fundo transparente)
        this.wood = wood;
    }

    @Override public Wood getWood() { return wood; }
    @Override public WoodPart getPart() { return WoodPart.LEAVES; }
}
