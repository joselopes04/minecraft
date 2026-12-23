package jogo.config;

/**
 * Parâmetros dos blocos (sem jME). Só tem constantes, agrupadas em classes aninhadas.
 */
public final class BlockConfig {
    private BlockConfig() {} // só constantes: não se instancia


    /** Cliques base para partir cada categoria de bloco (à mão ou com a ferramenta errada). */
    public static final class Mining {
        private Mining() {}
        /** Minérios: ferro, ouro, diamante, esmeralda. */
        public static final int CLICKS_ORE       = 12;
        /** Deepslate (mais duro que a pedra normal). */
        public static final int CLICKS_DEEPSLATE = 12;
        /** Pedras, carvão, fornalha. */
        public static final int CLICKS_STONE     = 8;
        /** Troncos, tábuas, baú, crafting table. */
        public static final int CLICKS_WOOD      = 6;
        /** Terra, areia, gravilha, neve, relva. */
        public static final int CLICKS_SOFT      = 3;
        /** Folhas, cacto, gelo, ... */
        public static final int CLICKS_OTHER     = 2;
    }
}
