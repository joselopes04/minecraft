package jogo.voxel.blocks;

import jogo.voxel.BlockMaterial;
import jogo.voxel.VoxelBlockType;

/**
 * Bloco de qualquer família com variantes: madeira (birch_log, birch_planks, ...),
 * pedra (granite, polished_granite, ...) e as que vierem.
 * Uma só classe para todas: o nome, as texturas e a transparência vêm da família ({@link BlockMaterial}).
 *
 * @param <P> o enum das partes da família (ex. WoodPart, StonePart)
 */
public class VariantBlockType<P extends Enum<P>> extends VoxelBlockType {
    private final BlockMaterial<P> family;
    private final P part;

    public VariantBlockType(BlockMaterial<P> family, P part) {
        super(family.blockName(part), family.isMultiTexture(part));
        this.family = family;
        this.part = part;
    }

    /** De que tipo é o bloco, ex. WoodType.BIRCH ou StoneType.GRANITE. */
    public BlockMaterial<P> getFamily() {
        return family;
    }

    /** Que parte é, ex. WoodPart.PLANKS ou StonePart.POLISHED. */
    public P getPart() {
        return part;
    }

    @Override
    public boolean isOpaque() {
        return family.isOpaque(part);
    }
}
