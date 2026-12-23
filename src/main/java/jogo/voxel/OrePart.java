package jogo.voxel;

/** Partes possíveis de uma família de minérios. */
public enum OrePart implements BlockPart {
    /** Minério na pedra normal (ex.: "iron_ore"). */
    ORE("ore", true),
    /** Minério no deepslate (ex.: "deepslate_iron_ore"). */
    DEEPSLATE_ORE("deepslate_ore", true),
    /** Bloco de recurso (ex.: "iron_block"). */
    BLOCK("block", false);

    private final String suffix;
    private final boolean rawOre;

    OrePart(String suffix, boolean rawOre) {
        this.suffix = suffix;
        this.rawOre = rawOre;
    }

    @Override
    public String suffix() { return suffix; }

    /**
     * Diz se esta parte é minério por fundir.
     *
     * @return true para minério (normal ou deepslate), false para o bloco de recurso
     */
    public boolean isRawOre() { return rawOre; }
}
