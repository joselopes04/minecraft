package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class SpruceLogItem extends Item {
    public SpruceLogItem() { this(1); }
    public SpruceLogItem(int quantity) { super("spruce_log", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.logId(WoodType.SPRUCE); }

    @Override
    public Item copyWithQuantity(int quantity) { return new SpruceLogItem(quantity); }
}
