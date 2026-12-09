package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class OakPlankItem extends Item {

    public OakPlankItem() {
        this(1);
    }

    public OakPlankItem(int quantity) {
        super("oak_plank", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() {
        return VoxelPalette.OAK_PLANK_ID;
    }

    @Override
    public Item copyWithQuantity(int qty) {
        return new OakPlankItem(qty);
    }
    
}
