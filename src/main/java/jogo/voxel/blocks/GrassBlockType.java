package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;
import jogo.gameobject.item.DirtItem;
import jogo.gameobject.item.Item;

public class GrassBlockType extends VoxelBlockType {
    public GrassBlockType() {
        super("grass", true);
    }

    /** Ao partir relva, o jogador recebe um item de terra. */
    @Override
    public Item createDrop() {
        return new DirtItem();
    }
}