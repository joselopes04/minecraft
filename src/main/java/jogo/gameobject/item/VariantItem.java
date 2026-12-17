package jogo.gameobject.item;

import jogo.voxel.BlockMaterial;
import jogo.voxel.blocks.VariantBlockType;

/**
 * Item de qualquer bloco de uma família com variantes (madeira, pedra, ...).
 * O nome é o do bloco (ex. "birch_planks", "polished_granite"), por isso a textura
 * (Textures/Items/<nome>.png), o empilhamento e as receitas continuam a funcionar.
 *
 * @param <P> o enum das partes da família (ex. WoodPart, StonePart)
 */
public class VariantItem<P extends Enum<P>> extends Item {
    private final BlockMaterial<P> family;
    private final P part;

    public VariantItem(BlockMaterial<P> family, P part) {
        this(family, part, 1);
    }

    public VariantItem(BlockMaterial<P> family, P part, int quantity) {
        super(family.blockName(part), DEFAULT_MAX_STACK, quantity);
        this.family = family;
        this.part = part;
    }

    /** O item que um bloco destes dá ao ser partido. */
    public static <P extends Enum<P>> VariantItem<P> of(VariantBlockType<P> block) {
        return new VariantItem<>(block.getFamily(), block.getPart());
    }

    public BlockMaterial<P> getFamily() { return family; }
    public P getPart() { return part; }

    @Override
    public byte getBlockId() {
        return family.blockId(part);
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new VariantItem<>(family, part, quantity);
    }
}
