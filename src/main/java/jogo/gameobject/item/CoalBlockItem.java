package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class CoalBlockItem extends Item {
    public CoalBlockItem() { this(1); }

    public CoalBlockItem(int quantity) {
        super("coal_block", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return VoxelPalette.COAL_BLOCK_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new CoalBlockItem(quantity); }
}
