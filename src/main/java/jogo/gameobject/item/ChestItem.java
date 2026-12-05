package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/** Item do baú, que se pode colocar no mundo. */
public class ChestItem extends Item {

    public ChestItem() { this(1); }

    public ChestItem(int quantity) {
        super("chest", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return VoxelPalette.CHEST_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new ChestItem(quantity); }
}
