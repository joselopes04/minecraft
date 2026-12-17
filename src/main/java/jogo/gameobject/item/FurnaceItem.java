package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/** Item da fornalha, que se pode colocar no mundo. */
public class FurnaceItem extends Item {

    public FurnaceItem() { this(1); }

    public FurnaceItem(int quantity) {
        super("furnace", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return VoxelPalette.FURNACE_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new FurnaceItem(quantity); }
}
