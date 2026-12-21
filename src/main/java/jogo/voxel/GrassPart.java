package jogo.voxel;

/** Partes de uma relva: cada tipo de relva tem um só bloco. */
public enum GrassPart implements BlockPart {
    BLOCK;

    /** Sufixo do nome, ex. SNOW -> "snow_grass". */
    @Override
    public String suffix() { return "grass"; }
}
