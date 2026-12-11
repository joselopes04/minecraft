package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class DarkOakLeavesItem extends Item {
    public DarkOakLeavesItem() { this(1); }
    public DarkOakLeavesItem(int quantity) { super("dark_oak_leaves", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.leavesId(WoodType.DARK_OAK); }

    @Override
    public Item copyWithQuantity(int quantity) { return new DarkOakLeavesItem(quantity); }
}
