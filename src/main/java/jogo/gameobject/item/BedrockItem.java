package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/** Item de bedrock: empilha até 64 e coloca um bloco de bedrock (inquebrável) no mundo. */
public class BedrockItem extends Item {

    public BedrockItem() {
        this(1);
    }

    public BedrockItem(int quantity) {
        super("bedrock", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() {
        return VoxelPalette.BEDROCK_ID;
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new BedrockItem(quantity);
    }
}
