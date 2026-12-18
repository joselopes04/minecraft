package jogo.voxel;

/**
 * Variantes de uma pedra. Nem todas as pedras têm todas as variantes:
 * cada {@link StoneType} declara as que tem.
 */
public enum StonePart implements BlockPart {
    RAW,       // natural, ex. "granite"
    POLISHED,  // polida, ex. "polished_granite"
    BRICKS;    // tijolos, ex. "deepslate_bricks"

    @Override
    public String suffix() { return name().toLowerCase(); }
}
