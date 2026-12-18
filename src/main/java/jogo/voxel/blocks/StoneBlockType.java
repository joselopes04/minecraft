package jogo.voxel.blocks;

import jogo.voxel.Stone;
import jogo.voxel.StonePart;
import jogo.voxel.VoxelBlockType;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.StoneItem;

/** Bloco de pedra de qualquer tipo e variante (granite, polished_granite, stone_bricks, ...). */
public class StoneBlockType extends VoxelBlockType {
    private final Stone stone;
    private final StonePart part;

    public StoneBlockType(Stone stone, StonePart part) {
        super(stone.blockName(part)); // ex. Textures/Blocos/polished_granite.png
        this.stone = stone;
        this.part = part;
    }

    /** De que pedra é este bloco. */
    public Stone getStone() {
        return stone;
    }

    /** Que variante é (natural, polida ou tijolos). */
    public StonePart getPart() {
        return part;
    }

    /** Ao partir pedra, o jogador recebe a mesma pedra e variante. */
    @Override
    public Item createDrop() {
        return new StoneItem(stone, part);
    }
}
