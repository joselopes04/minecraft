package jogo.gameobject.item;

import java.util.Objects;

import jogo.voxel.BlockFamily;
import jogo.voxel.BlockPart;

/**
 * Um item de qualquer família. O nome é o do bloco, por isso receitas e ícones continuam iguais.
 *
 * @param <P> tipo das variantes da família (ex.: WoodPart)
 */
public class FamilyItem<P extends BlockPart> extends Item {
    /** Família do bloco (ex.: carvalho, granito). */
    private final BlockFamily<P> family;
    /** Variante dentro da família (ex.: PLANKS, LOG). */
    private final P part;

    /**
     * Cria 1 unidade da variante indicada.
     *
     * @param family família do bloco
     * @param part variante dentro da família
     * @throws IllegalArgumentException se a família não tiver esta variante
     * @throws NullPointerException se family ou part forem null
     */
    public FamilyItem(BlockFamily<P> family, P part) {
        this(family, part, 1);
    }

    /**
     * Cria uma pilha da variante indicada.
     *
     * @param family família do bloco
     * @param part variante dentro da família
     * @param quantity quantidade
     * @throws IllegalArgumentException se a família não tiver esta variante
     * @throws NullPointerException se family ou part forem null
     */
    public FamilyItem(BlockFamily<P> family, P part, int quantity) {
        super(requireValidName(family, part), DEFAULT_MAX_STACK, quantity);
        this.family = family;
        this.part = part;
    }

    /**
     * Recusa combinações que não existem (ex. GRANITE + BRICKS): o id não estaria registado
     * no VoxelPalette e o bloco colocado passava a ser ar sem aviso.
     * @throws IllegalArgumentException se a família não tiver esta variante
     */
    private static <P extends BlockPart> String requireValidName(BlockFamily<P> family, P part) {
        Objects.requireNonNull(family, "family");
        Objects.requireNonNull(part, "part");
        if (!family.hasPart(part)) {
            throw new IllegalArgumentException(family.id() + " não tem a variante " + part.suffix());
        }
        return family.blockName(part);
    }

    /**
     * Devolve a família do bloco.
     *
     * @return a família
     */
    public BlockFamily<P> getFamily() { return family; }

    /**
     * Devolve a variante dentro da família.
     *
     * @return a variante
     */
    public P getPart() { return part; }

    /** Pergunta à família o id do bloco a colocar. */
    @Override
    public byte getBlockId() { return family.blockId(part); }

    @Override
    public Item copyWithQuantity(int quantity) { return new FamilyItem<>(family, part, quantity); }
}
