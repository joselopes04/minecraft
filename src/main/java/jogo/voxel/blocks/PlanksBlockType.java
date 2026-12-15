package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;
import jogo.voxel.Wood;
import jogo.voxel.WoodPart;

public class PlanksBlockType extends VoxelBlockType implements WoodBlock {
    private final Wood wood;

    public PlanksBlockType(Wood wood) {
        super(wood.id() + "_planks"); // ex. birch_planks.png
        this.wood = wood;
    }

    @Override public Wood getWood() { return wood; }
    @Override public WoodPart getPart() { return WoodPart.PLANKS; }
}
