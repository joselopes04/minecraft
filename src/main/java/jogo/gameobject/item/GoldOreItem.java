package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class GoldOreItem extends Item {
    public GoldOreItem() { this(1); }
    public GoldOreItem(int quantity) { super("gold_ore", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.GOLD_ORE_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new GoldOreItem(quantity); }
    
}
