package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class SpruceLeavesItem extends Item {
    public SpruceLeavesItem() { this(1); }
    public SpruceLeavesItem(int quantity) { super("spruce_leaves", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.leavesId(WoodType.SPRUCE); }

    @Override
    public Item copyWithQuantity(int quantity) { return new SpruceLeavesItem(quantity); }
}
