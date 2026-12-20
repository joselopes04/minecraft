package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class IronBlockItem extends Item {
    public IronBlockItem() { this(1); }

    public IronBlockItem(int quantity) {
        super("iron_block", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return VoxelPalette.IRON_BLOCK_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new IronBlockItem(quantity); }
}
