package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

import jogo.voxel.WoodType;

public class OakLogItem extends Item {
    public OakLogItem() { this(1); }
    public OakLogItem(int quantity) { super("oak_log", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.logId(WoodType.OAK); }

    @Override
    public Item copyWithQuantity(int quantity) { return new OakLogItem(quantity); }
}
