package jogo.voxel.blocks;

import jogo.gameobject.item.Item;
import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import jogo.voxel.VoxelBlockType;

/** Bloco de gelo: sólido e opaco (não se vê através dele). */
public class IceBlockType extends VoxelBlockType {
    /** Cria o tipo de bloco "ice". */
    public IceBlockType() {
        super("ice"); // textura: Textures/Blocos/ice.png
    }

    /** Ao partir gelo, o jogador recebe um item de gelo. */
    @Override
    public Item createDrop() {
        return new SimpleItem(SimpleItemType.ICE);
    }
}
