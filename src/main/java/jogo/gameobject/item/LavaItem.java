package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class LavaItem extends Item {
    public LavaItem() { this(1); }
    public LavaItem(int quantity) { super("lava", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.LAVA_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new LavaItem(quantity); }
}
