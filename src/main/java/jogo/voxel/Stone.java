package jogo.voxel;

/**
 * O que qualquer tipo de pedra tem de saber dizer.
 * Implementada pelo enum {@link StoneType}. Herda de {@link BlockMaterial},
 * por isso usa o bloco e o item genéricos.
 */
public interface Stone extends BlockMaterial<StonePart> {

    /** Esta pedra tem esta variante? (ex. o granito não tem tijolos) */
    @Override
    boolean hasPart(StonePart part);

    /**
     * Nome do bloco, do item e da textura de uma variante:
     * RAW -> "granite", POLISHED -> "polished_granite", BRICKS -> "granite_bricks".
     */
    @Override
    default String blockName(StonePart part) {
        return switch (part) {
            case RAW      -> id();
            case POLISHED -> "polished_" + id();
            case BRICKS   -> id() + "_bricks";
        };
    }

    @Override
    default byte blockId(StonePart part) {
        return VoxelPalette.stoneId(this, part);
    }
}
