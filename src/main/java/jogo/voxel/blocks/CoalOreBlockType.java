package jogo.voxel.blocks;

import jogo.gameobject.item.CoalOreItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;


public class CoalOreBlockType extends VoxelBlockType {
    public CoalOreBlockType() {
        super("coal_ore");
    }

    /** Ao partir bloco de minério de carvão, o jogador recebe um item de minério de carvão. */
    @Override
    public Item createDrop() {
        return new CoalOreItem();
    }
}