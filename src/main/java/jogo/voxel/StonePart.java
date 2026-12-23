package jogo.voxel;

/**
 * Variantes de uma pedra. Nem todas as pedras têm todas as variantes:
 * cada {@link StoneType} declara as que tem.
 */
public enum StonePart implements BlockPart {
    /** Natural, ex. "granite". */
    RAW,
    /** Polida, ex. "polished_granite". */
    POLISHED,
    /** Tijolos, ex. "deepslate_bricks". */
    BRICKS;

    @Override
    public String suffix() { return name().toLowerCase(); }
}
