package jogo.gameobject.item;

import jogo.voxel.Stone;
import jogo.voxel.StonePart;
import jogo.voxel.VoxelPalette;

/**
 * Item de qualquer pedra e variante (stone, granite, polished_granite, stone_bricks, ...), que pode ser
 * recolhido, empilhado (até 64), guardado no inventário e colocado de volta no mundo.
 * O nome é o do bloco (ex. "stone"), por isso as receitas que pedem "stone" continuam a funcionar
 * e o ícone é Textures/Items/<nome>.png.
 */
public class StoneItem extends Item {
    private final Stone stone;
    private final StonePart part;

    /** Pedra natural (variante RAW). */
    public StoneItem(Stone stone) {
        this(stone, StonePart.RAW, 1);
    }

    /** Pilha de pedra natural (variante RAW). */
    public StoneItem(Stone stone, int quantity) {
        this(stone, StonePart.RAW, quantity);
    }

    public StoneItem(Stone stone, StonePart part) {
        this(stone, part, 1);
    }

    public StoneItem(Stone stone, StonePart part, int quantity) {
        super(stone.blockName(part), DEFAULT_MAX_STACK, quantity);
        this.stone = stone;
        this.part = part;
    }

    public Stone getStone() { return stone; }
    public StonePart getPart() { return part; }

    @Override
    public byte getBlockId() {
        return VoxelPalette.stoneId(stone, part);
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new StoneItem(stone, part, quantity);
    }
}
