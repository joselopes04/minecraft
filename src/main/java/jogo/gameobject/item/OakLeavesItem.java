package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class OakLeavesItem extends Item {
    public OakLeavesItem() { this(1); }
    public OakLeavesItem(int quantity) { super("oak_leaves", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.leavesId(WoodType.OAK); }

    @Override
    public Item copyWithQuantity(int quantity) { return new OakLeavesItem(quantity); }
}
