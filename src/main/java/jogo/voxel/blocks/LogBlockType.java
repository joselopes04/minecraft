package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;
import jogo.voxel.WoodType;

public class LogBlockType extends VoxelBlockType {
    public LogBlockType(WoodType wood) {
        super(wood.id() + "_log", true); // ex. birch_log_top.png e birch_log_side.png
    }
}
