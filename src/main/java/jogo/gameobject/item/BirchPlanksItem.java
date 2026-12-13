package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class BirchPlanksItem extends Item {
    public BirchPlanksItem() { this(1); }
    public BirchPlanksItem(int quantity) { super("birch_planks", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.planksId(WoodType.BIRCH); }

    @Override
    public Item copyWithQuantity(int quantity) { return new BirchPlanksItem(quantity); }
}
