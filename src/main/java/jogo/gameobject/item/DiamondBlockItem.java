package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class DiamondBlockItem extends Item {
    public DiamondBlockItem() { this(1); }

    public DiamondBlockItem(int quantity) {
        super("diamond_block", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return VoxelPalette.DIAMOND_BLOCK_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new DiamondBlockItem(quantity); }
}
