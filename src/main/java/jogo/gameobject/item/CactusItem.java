package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class CactusItem extends Item {
    public CactusItem() { this(1); }
    public CactusItem(int quantity) { super("cactus", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.CACTUS_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new CactusItem(quantity); }
}
