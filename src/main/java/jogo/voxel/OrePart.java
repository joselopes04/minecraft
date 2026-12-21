package jogo.voxel;

/** Partes possíveis de uma família de minérios. */
public enum OrePart implements BlockPart {
    ORE("ore"),
    BLOCK("block");

    private final String suffix;

    OrePart(String suffix) { this.suffix = suffix; }

    @Override
    public String suffix() { return suffix; }
}
