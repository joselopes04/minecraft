package jogo.voxel.blocks;

import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolType;
import jogo.voxel.BlockFamily;
import jogo.voxel.BlockPart;
import jogo.voxel.VoxelBlockType;

/**
 * Um bloco de qualquer família. Não decide nada sozinho: pergunta sempre à família.
 *
 * @param <P> tipo das partes da família (ex.: WoodPart)
 */
public class FamilyBlockType<P extends BlockPart> extends VoxelBlockType {
    private final BlockFamily<P> family;
    private final P part;

    /**
     * Cria o bloco de uma parte de uma família (ex.: o tronco de carvalho).
     *
     * @param family família do bloco (ex.: WoodType.OAK)
     * @param part parte do bloco (ex.: WoodPart.LOG)
     */
    public FamilyBlockType(BlockFamily<P> family, P part) {
        super(family.blockName(part), family.isMultiTexture(part));
        this.family = family;
        this.part = part;
    }

    /**
     * Devolve a família do bloco.
     *
     * @return a família
     */
    public BlockFamily<P> getFamily() { return family; }

    /**
     * Devolve a parte do bloco.
     *
     * @return a parte
     */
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
