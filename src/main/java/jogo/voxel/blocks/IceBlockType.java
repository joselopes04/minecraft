package jogo.voxel.blocks;

import jogo.gameobject.item.IceItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;

/** Bloco de gelo: sólido e opaco (não se vê através dele). */
public class IceBlockType extends VoxelBlockType {
    public IceBlockType() {
        super("ice"); // textura: Textures/Blocos/ice.png
    }

    /** Ao partir gelo, o jogador recebe um item de gelo. */
    @Override
    public Item createDrop() {
        return new IceItem();
    }
}
