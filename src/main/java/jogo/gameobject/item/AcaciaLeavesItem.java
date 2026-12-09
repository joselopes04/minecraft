package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class AcaciaLeavesItem extends Item {
    public AcaciaLeavesItem() { this(1); }
    public AcaciaLeavesItem(int quantity) { super("acacia_leaves", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.leavesId(WoodType.ACACIA); }

    @Override
    public Item copyWithQuantity(int quantity) { return new AcaciaLeavesItem(quantity); }
}
