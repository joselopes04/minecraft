package jogo.voxel;

/**
 * Tipos de madeira. Cada madeira tem um índice FIXO que define os ids dos seus blocos:
 *   log    = 50 + index
 *   planks = 60 + index
 *   leaves = 70 + index
 * Para acrescentar uma madeira: uma linha aqui (com o próximo índice livre) + as texturas.
 */
public enum WoodType implements Wood {
    OAK(0), BIRCH(1), SPRUCE(2), JUNGLE(3), ACACIA(4), DARK_OAK(5);

    private final int index;

    WoodType(int index) {
        this.index = index;
    }

    /** Índice fixo (não depende da ordem das constantes no enum). */
    @Override
    public int index() {
        return index;
    }

    /** Prefixo usado nos nomes dos blocos e das texturas, ex. DARK_OAK -> "dark_oak". */
    @Override
    public String id() {
        return name().toLowerCase();
    }
}
