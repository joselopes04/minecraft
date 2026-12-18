package jogo.voxel.blocks;

import jogo.gameobject.item.FamilyItem;
import jogo.gameobject.item.Item;
import jogo.voxel.BlockFamily;
import jogo.voxel.BlockPart;
import jogo.voxel.VoxelBlockType;

/** Um bloco de qualquer família. Não decide nada sozinho: pergunta sempre à família. */
public class FamilyBlockType<P extends BlockPart> extends VoxelBlockType {
    private final BlockFamily<P> family;
    private final P part;

    public FamilyBlockType(BlockFamily<P> family, P part) {
        super(family.blockName(part), family.isMultiTexture(part));
        this.family = family;
        this.part = part;
    }

    public BlockFamily<P> getFamily() { return family; }
    public P getPart() { return part; }

    /** Pergunta à família se esta parte é opaca. */
    @Override
    public boolean isOpaque() { return family.isOpaque(part); }

    /** Factory Method: o bloco cria o item que dá ao ser partido. */
    @Override
    public Item createDrop() { return new FamilyItem<>(family, part); }
}
