package jogo.voxel;

/** Uma parte de um bloco de família (ex. LOG, PLANKS, RAW, POLISHED). */
public interface BlockPart {
    /**
     * Sufixo que a parte acrescenta ao nome da família.
     *
     * @return o sufixo (ex.: "planks" em "oak_planks")
     */
    String suffix();
}
