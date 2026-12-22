package jogo.voxel.blocks;

import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolType;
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

    /** Factory Method: pergunta à família que item dá ao ser partido. */
    @Override
    public Item createDrop() { return family.createDrop(part); }

    /** A dureza também é decidida pela família. */
    @Override
    public int getHardness() { return family.getHardness(part); }

    @Override
    public ToolType getPreferredTool() { return family.getPreferredTool(part); }

    @Override
    public int getRequiredTier() { return family.getRequiredTier(part); }
}
