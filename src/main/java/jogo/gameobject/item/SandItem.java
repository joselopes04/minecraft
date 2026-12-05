package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/** Item de areia: empilha até 64 e coloca um bloco de areia no mundo. */
public class SandItem extends Item {

    public SandItem() {
        this(1);
    }

    public SandItem(int quantity) {
        super("sand", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() {
        return VoxelPalette.SAND_ID;
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new SandItem(quantity);
    }
}
