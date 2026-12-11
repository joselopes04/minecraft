package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class GravelItem extends Item {
    public GravelItem() { this(1); }
    public GravelItem(int quantity) { super("gravel", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.GRAVEL_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new GravelItem(quantity); }
}
