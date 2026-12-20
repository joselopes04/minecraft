package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class GoldBlockItem extends Item {
    public GoldBlockItem() { this(1); }

    public GoldBlockItem(int quantity) {
        super("gold_block", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return VoxelPalette.GOLD_BLOCK_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new GoldBlockItem(quantity); }
}
