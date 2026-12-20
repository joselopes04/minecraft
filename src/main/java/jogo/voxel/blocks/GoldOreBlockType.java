package jogo.voxel.blocks;

import jogo.gameobject.item.GoldOreItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;


public class GoldOreBlockType extends VoxelBlockType {
    public GoldOreBlockType() {
        super("gold_ore");
    }

    /** Ao partir ouro, o jogador recebe um item de ouro. */
    @Override
    public Item createDrop() {
        return new GoldOreItem();
    }
}