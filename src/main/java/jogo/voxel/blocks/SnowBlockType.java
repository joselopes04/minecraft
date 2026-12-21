package jogo.voxel.blocks;

import jogo.gameobject.item.Item;
import jogo.gameobject.item.SnowItem;
import jogo.voxel.VoxelBlockType;

/** Bloco de neve: bloco sólido normal. */
public class SnowBlockType extends VoxelBlockType {
    public SnowBlockType() {
        super("snow"); // textura: Textures/Blocos/snow.png
    }

    /** Ao partir neve, o jogador recebe um item de neve. */
    @Override
    public Item createDrop() {
        return new SnowItem();
    }
}
