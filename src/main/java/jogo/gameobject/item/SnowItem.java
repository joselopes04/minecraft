package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/** Item de neve: empilha até 64 e coloca um bloco de neve no mundo. */
public class SnowItem extends Item {

    public SnowItem() {
        this(1);
    }

    public SnowItem(int quantity) {
        super("snow", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() {
        return VoxelPalette.SNOW_ID;
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new SnowItem(quantity);
    }
}
