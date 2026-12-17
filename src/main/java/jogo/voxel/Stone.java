package jogo.voxel;

/**
 * O que qualquer tipo de pedra tem de saber dizer.
 * Implementada pelo enum {@link StoneType}; o bloco e o item de pedra só dependem desta interface.
 */
public interface Stone {

    /** Nome base da pedra, ex. "granite". */
    String id();

    /** Índice fixo usado nos ids dos blocos (ver VoxelPalette.stoneId). */
    int index();

    /** Esta pedra tem esta variante? (ex. o granito não tem tijolos) */
    boolean hasPart(StonePart part);

    /**
     * Nome do bloco, do item e da textura de uma variante:
     * RAW -> "granite", POLISHED -> "polished_granite", BRICKS -> "granite_bricks".
     */
    default String blockName(StonePart part) {
        return switch (part) {
            case RAW      -> id();
            case POLISHED -> "polished_" + id();
            case BRICKS   -> id() + "_bricks";
        };
    }
}
