package jogo.voxel;

/** Partes de uma madeira: cada tipo de madeira tem um bloco de cada parte. */
public enum WoodPart implements BlockPart {
    /** Tronco. */
    LOG,
    /** Tábuas. */
    PLANKS,
    /** Folhas. */
    LEAVES;

    /** Sufixo do nome, ex. PLANKS -> "planks" (birch_planks). */
    @Override
    public String suffix() {
        return name().toLowerCase();
    }
}
