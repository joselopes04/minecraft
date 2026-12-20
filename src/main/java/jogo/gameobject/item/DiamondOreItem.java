package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class DiamondOreItem extends Item {
    public DiamondOreItem() { this(1); }
    public DiamondOreItem(int quantity) { super("diamond_ore", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.DIAMOND_ORE_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new DiamondOreItem(quantity); }
}
