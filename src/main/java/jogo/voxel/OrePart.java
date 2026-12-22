package jogo.voxel;

/** Partes possíveis de uma família de minérios. */
public enum OrePart implements BlockPart {
    ORE("ore", true),
    DEEPSLATE_ORE("deepslate_ore", true),
    BLOCK("block", false);

    private final String suffix;
    private final boolean rawOre;

    OrePart(String suffix, boolean rawOre) {
        this.suffix = suffix;
        this.rawOre = rawOre;
    }

    @Override
    public String suffix() { return suffix; }

    /** True se é minério por fundir (normal ou deepslate), false para o bloco de recurso. */
    public boolean isRawOre() { return rawOre; }
}
