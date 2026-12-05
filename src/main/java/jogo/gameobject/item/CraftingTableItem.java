package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/** Item da mesa de crafting, que se pode colocar no mundo. */
public class CraftingTableItem extends Item {

    public CraftingTableItem() { this(1); }

    public CraftingTableItem(int quantity) {
        super("crafting_table", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return VoxelPalette.CRAFTING_TABLE_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new CraftingTableItem(quantity); }
}
