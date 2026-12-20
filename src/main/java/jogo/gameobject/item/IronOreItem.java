package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class IronOreItem extends Item {
    public IronOreItem() { this(1); }
    public IronOreItem(int quantity) { super("iron_ore", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.IRON_ORE_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new IronOreItem(quantity); }
}

