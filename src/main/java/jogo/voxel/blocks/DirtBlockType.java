package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;
import jogo.gameobject.item.DirtItem;
import jogo.gameobject.item.Item;

public class DirtBlockType extends VoxelBlockType {
    public DirtBlockType() {
        super("dirt");
    }

    /** Ao partir terra, o jogador recebe um item de terra. */
    @Override
    public Item createDrop() {
        return new DirtItem();
    }
}