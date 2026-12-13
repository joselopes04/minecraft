package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class BirchLeavesItem extends Item {
    public BirchLeavesItem() { this(1); }
    public BirchLeavesItem(int quantity) { super("birch_leaves", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.leavesId(WoodType.BIRCH); }

    @Override
    public Item copyWithQuantity(int quantity) { return new BirchLeavesItem(quantity); }
}
