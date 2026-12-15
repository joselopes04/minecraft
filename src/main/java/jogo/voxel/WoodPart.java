package jogo.voxel;

/** Partes de uma madeira: cada tipo de madeira tem um bloco de cada parte. */
public enum WoodPart {
    LOG, PLANKS, LEAVES;

    /** Sufixo do nome, ex. PLANKS -> "planks" (birch_planks). */
    public String suffix() {
        return name().toLowerCase();
    }
}
