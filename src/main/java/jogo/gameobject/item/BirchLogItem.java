package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class BirchLogItem extends Item {
    public BirchLogItem() { this(1); }
    public BirchLogItem(int quantity) { super("birch_log", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.logId(WoodType.BIRCH); }

    @Override
    public Item copyWithQuantity(int quantity) { return new BirchLogItem(quantity); }
}
