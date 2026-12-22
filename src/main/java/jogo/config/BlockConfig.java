package jogo.config;

// Parâmetros dos blocos (sem jME)
public final class BlockConfig {
    private BlockConfig() {} // só constantes: não se instancia


    // Cliques base para partir cada categoria de bloco (à mão ou com a ferramenta errada).
    public static final class Mining {
        private Mining() {}
        public static final int CLICKS_ORE       = 12; // ferro, ouro, diamante, esmeralda
        public static final int CLICKS_DEEPSLATE = 12; // deepslate (mais duro que a pedra normal)
        public static final int CLICKS_STONE     = 8;  // pedras, carvão, fornalha
        public static final int CLICKS_WOOD      = 6;  // troncos, tábuas, baú, crafting table
        public static final int CLICKS_SOFT      = 3;  // terra, areia, gravilha, neve, relva
        public static final int CLICKS_OTHER     = 2;  // folhas, cacto, gelo, ...
    }
}
