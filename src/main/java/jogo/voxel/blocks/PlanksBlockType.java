package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;
import jogo.voxel.WoodType;

public class PlanksBlockType extends VoxelBlockType {
    public PlanksBlockType(WoodType wood) {
        super(wood.id() + "_planks"); // ex. birch_planks.png
    }
}
