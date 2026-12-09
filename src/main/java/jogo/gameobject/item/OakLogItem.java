package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

public class OakLogItem extends Item {
    
    public OakLogItem() {
        this(1);
    }

    public OakLogItem(int quantity) {
        super("oak_log", DEFAULT_MAX_STACK, quantity);
    }

        @Override
    public byte getBlockId() {
        return VoxelPalette.OAK_LOG_ID;
    }

    @Override
    public Item copyWithQuantity(int qty) {
        return new OakLogItem(qty);
    }
}
