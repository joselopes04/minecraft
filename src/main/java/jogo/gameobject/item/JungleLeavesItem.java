package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class JungleLeavesItem extends Item {
    public JungleLeavesItem() { this(1); }
    public JungleLeavesItem(int quantity) { super("jungle_leaves", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.leavesId(WoodType.JUNGLE); }

    @Override
    public Item copyWithQuantity(int quantity) { return new JungleLeavesItem(quantity); }
}
