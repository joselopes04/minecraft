package jogo.voxel;

/**
 * Tipos de madeira. A posição na lista (ordinal) define os ids:
 *   log    = 50 + ordinal
 *   planks = 60 + ordinal
 *   leaves = 70 + ordinal
 */
public enum WoodType {
    OAK, BIRCH, SPRUCE, JUNGLE, ACACIA, DARK_OAK;

    /** Prefixo usado nos nomes dos blocos e das texturas, ex. DARK_OAK -> "dark_oak". */
    public String id() {
        return name().toLowerCase();
    }
}
