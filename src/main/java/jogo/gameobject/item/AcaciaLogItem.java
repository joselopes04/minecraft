package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class AcaciaLogItem extends Item {
    public AcaciaLogItem() { this(1); }
    public AcaciaLogItem(int quantity) { super("acacia_log", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.logId(WoodType.ACACIA); }

    @Override
    public Item copyWithQuantity(int quantity) { return new AcaciaLogItem(quantity); }
}
