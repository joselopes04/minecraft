package jogo.config;

/**
 * Parâmetros da geração do terreno: oceanos, relevo, lagos de lava, biomas e árvores.
 */
public final class TerrainConfig {
    private TerrainConfig() {} // só constantes: não se instancia


    /** Parâmetros dos oceanos. */
    public static final class Ocean {
        private Ocean() {}
        /** Frequência muito baixa = oceanos e continentes com milhares de blocos. */
        public static final double CONTINENT_SCALE = 0.0007;
        /** Abaixo deste valor de ruído é oceano (maior = mais oceano). */
        public static final double OCEAN_THRESHOLD = -0.05;
        /** Largura da transição terra/mar (maior = costas mais suaves). */
        public static final double COAST_WIDTH = 0.12;
        /** Altura média do fundo do oceano. */
        public static final int OCEAN_FLOOR = 44;
        /** Variação do fundo do oceano. */
        public static final int OCEAN_FLOOR_AMPLITUDE = 8;
    }

    /** Parâmetros do relevo (a altura média e a amplitude vêm de cada Biome). */
    public static final class Relief {
        private Relief() {}
        /** Frequência do relevo: menor valor = colinas mais largas e suaves. */
        public static final double RELIEF_SCALE = 0.008;

        // Parâmetros do Perlin Noise
        /** Número de camadas de detalhe (oitavas) somadas. */
        public static final int OCTAVES = 4;
        /** Peso de cada oitava seguinte na altura. */
        public static final double PERSISTENCE = 0.5;
        /** Frequência de cada oitava seguinte em relação à anterior. */
        public static final double LACUNARITY = 2.0;

        /** Nível do mar (altura da superfície da água). */
        public static final int SEA_LEVEL = 64;
        /** Altura a partir da qual o terreno é desenhado por pedras. */
        public static final int PEAK_HEIGHT = 105;
        /** Acima de PEAK_HEIGHT + isto, o topo fica com neve. */
        public static final int SNOW_PEAK_OFFSET = 25;
        /** Abaixo desta altura a pedra (e os minérios) passam a deepslate. */
        public static final int DEEPSLATE_LEVEL = 20;
    }

    /** Parâmetros dos lagos de lava. */
    public static final class LavaLakes {
        private LavaLakes() {}
        /** O mundo é dividido em células de 64x64; cada uma tem no máximo 1 lago. */
        public static final int LAVA_CELL = 64;
        /** Probabilidade de uma célula ter lago (1 em 2). */
        public static final double LAVA_LAKE_CHANCE = 0.5;
        /** Raio mínimo do lago, em blocos. */
        public static final int LAVA_MIN_RADIUS = 4;
        /** Raio máximo do lago, em blocos. */
        public static final int LAVA_MAX_RADIUS = 8;
        /** Profundidade mínima do lago, em blocos. */
        public static final int LAVA_MIN_DEPTH = 2;
        /** Profundidade máxima do lago, em blocos. */
        public static final int LAVA_MAX_DEPTH = 4;
        /** Mantém o lago (com a borda irregular) dentro da sua célula. */
        public static final int LAVA_MARGIN = LAVA_MAX_RADIUS + 3;
    }

    /** Parâmetros dos biomas. */
    public static final class Biomes {
        private Biomes() {}
        /** Frequência muito baixa (comparada com o relevo) para os biomas terem centenas de blocos. */
        public static final double BIOME_SCALE = 0.0015;
        /** Número de oitavas do ruído dos biomas. */
        public static final int OCTAVES = 3;
        /** Peso de cada oitava seguinte. */
        public static final double PERSISTENCE = 0.5;
        /** Frequência de cada oitava seguinte em relação à anterior. */
        public static final double LACUNARITY = 2.0;

        /** Quanto maior, mais estreitas as transições entre biomas. */
        public static final double BLEND_POWER = 4.0;
    }

    /** Parâmetros das árvores. */
    public static final class Trees {
        private Trees() {}
        /** Tamanho de cada célula de árvores (no máximo 1 árvore por célula). */
        public static final int TREE_CELL = 7;
        /** Distância máxima de um bloco da árvore ao seu tronco (acácia: desvio 2 + copa 3). */
        public static final int MAX_TREE_RADIUS = 5;
        /** Na floresta, parte das árvores são carvalhos. */
        public static final double FOREST_OAK_CHANCE = 0.25;
    }
}
