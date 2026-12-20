package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class EmeraldBlockItem extends Item {
    public EmeraldBlockItem() { this(1); }

    public EmeraldBlockItem(int quantity) {
        super("emerald_block", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return VoxelPalette.EMERALD_BLOCK_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new EmeraldBlockItem(quantity); }
}
