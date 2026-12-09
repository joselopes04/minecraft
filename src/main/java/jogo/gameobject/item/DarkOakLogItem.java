package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class DarkOakLogItem extends Item {
    public DarkOakLogItem() { this(1); }
    public DarkOakLogItem(int quantity) { super("dark_oak_log", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.logId(WoodType.DARK_OAK); }

    @Override
    public Item copyWithQuantity(int quantity) { return new DarkOakLogItem(quantity); }
}
