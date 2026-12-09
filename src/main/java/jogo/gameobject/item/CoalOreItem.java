package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class CoalOreItem extends Item {
    public CoalOreItem() { this(1); }
    public CoalOreItem(int quantity) { super("coal_ore", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.COAL_ORE_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new CoalOreItem(quantity); }
}
