package jogo.voxel.blocks;

import jogo.gameobject.item.GoldBlockItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;


public class GoldBlockBlockType extends VoxelBlockType {
    public GoldBlockBlockType() {
        super("gold_block");
    }

    /** Ao partir bloco de ouro, o jogador recebe um item de bloco de ouro. */
    @Override
    public Item createDrop() {
        return new GoldBlockItem();
    }
}