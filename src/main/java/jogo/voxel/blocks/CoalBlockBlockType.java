package jogo.voxel.blocks;

import jogo.gameobject.item.CoalBlockItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;


public class CoalBlockBlockType extends VoxelBlockType {
    public CoalBlockBlockType() {
        super("coal_block");
    }

    /** Ao partir bloco de carvão, o jogador recebe um item de bloco de carvão. */
    @Override
    public Item createDrop() {
        return new CoalBlockItem();
    }
}