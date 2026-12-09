package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class JungleLogItem extends Item {
    public JungleLogItem() { this(1); }
    public JungleLogItem(int quantity) { super("jungle_log", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.logId(WoodType.JUNGLE); }

    @Override
    public Item copyWithQuantity(int quantity) { return new JungleLogItem(quantity); }
}
