package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/** Item de gelo: empilha até 64 e coloca um bloco de gelo no mundo. */
public class IceItem extends Item {

    public IceItem() {
        this(1);
    }

    public IceItem(int quantity) {
        super("ice", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() {
        return VoxelPalette.ICE_ID;
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new IceItem(quantity);
    }
}
