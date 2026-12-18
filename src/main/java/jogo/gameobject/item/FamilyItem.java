package jogo.gameobject.item;

import jogo.voxel.BlockFamily;
import jogo.voxel.BlockPart;

/** Um item de qualquer família. O nome é o do bloco, por isso receitas e ícones continuam iguais. */
public class FamilyItem<P extends BlockPart> extends Item {
    private final BlockFamily<P> family;
    private final P part;

    public FamilyItem(BlockFamily<P> family, P part) {
        this(family, part, 1);
    }

    public FamilyItem(BlockFamily<P> family, P part, int quantity) {
        super(family.blockName(part), DEFAULT_MAX_STACK, quantity);
        this.family = family;
        this.part = part;
    }

    public BlockFamily<P> getFamily() { return family; }
    public P getPart() { return part; }

    /** Pergunta à família o id do bloco a colocar. */
    @Override
    public byte getBlockId() { return family.blockId(part); }

    @Override
    public Item copyWithQuantity(int quantity) { return new FamilyItem<>(family, part, quantity); }
}
