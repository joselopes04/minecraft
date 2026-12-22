package jogo.config;

// Parâmetros da geração do terreno: oceanos, relevo, lagos de lava, biomas e árvores
public final class TerrainConfig {
    private TerrainConfig() {} // só constantes: não se instancia


    // Parâmetros dos oceanos
    public static final class Ocean {
        private Ocean() {}
        public static final double CONTINENT_SCALE = 0.0007; // Frequência muito baixa = oceanos e continentes com milhares de blocos
        public static final double OCEAN_THRESHOLD = -0.05;  // Abaixo deste valor de ruído é oceano (maior = mais oceano)
        public static final double COAST_WIDTH = 0.12;  // Largura da transição terra/mar (maior = costas mais suaves)
        public static final int OCEAN_FLOOR = 44; // Altura média do fundo do oceano
        public static final int OCEAN_FLOOR_AMPLITUDE = 8;   // Variação do fundo do oceano
    }

    // Parâmetros do relevo (a altura média e a amplitude vêm de cada Biome)
    public static final class Relief {
        private Relief() {}
        public static final double SCALE = 0.008; // Controlando a frequência do relevo, menor valor = colinas mais largas e suaves

        // Parâmetros do Perlin Noise
        public static final int OCTAVES = 4; // Número de camadas de detalhe somadas
        public static final double PERSISTENCE = 0.5; // Peso de cada oitava seguinte na altura
        public static final double LACUNARITY = 2.0; // Frequência de cada oitava seguinte em relação à anterior

        public static final int SEA_LEVEL = 64;
        public static final int PEAK_HEIGHT = 105; // Altura a partir da qual o terreno é desenhado por pedras
        public static final int SNOW_PEAK_OFFSET = 25; // Acima de PEAK_HEIGHT + isto, o topo fica com neve
        public static final int DEEPSLATE_LEVEL = 20; // Abaixo desta altura a pedra (e os minérios) passam a deepslate
    }

    // Parâmetros dos lagos de lava
    public static final class LavaLakes {
        private LavaLakes() {}
        public static final int LAVA_CELL = 64;              // O mundo é dividido em células de 64x64; cada uma tem no máximo 1 lago
        public static final double LAVA_LAKE_CHANCE = 0.5;   // Probabilidade de uma célula ter lago 1 em 2
        public static final int LAVA_MIN_RADIUS = 4;
        public static final int LAVA_MAX_RADIUS = 8;
        public static final int LAVA_MIN_DEPTH = 2;
        public static final int LAVA_MAX_DEPTH = 4;
        public static final int LAVA_MARGIN = LAVA_MAX_RADIUS + 3; // Mantém o lago (com a borda irregular) dentro da sua célula
    }

    // Parâmetros dos biomas
    public static final class Biomes {
        private Biomes() {}
        // Frequência muito baixa (comparada com o relevo) para os biomas terem centenas de blocos
        public static final double BIOME_SCALE = 0.0015;
        public static final int OCTAVES = 3;
        public static final double PERSISTENCE = 0.5;
        public static final double LACUNARITY = 2.0;

        // Quanto maior, mais estreitas as transições entre biomas
        public static final double BLEND_POWER = 4.0;
    }

    // Parâmetros das árvores
    public static final class Trees {
        private Trees() {}
        public static final int CELL = 7;       // Tamanho de cada célula de árvores (no máximo 1 árvore por célula)
        public static final int MAX_REACH = 5;   // Distância máxima de um bloco da árvore ao seu tronco (acácia: desvio 2 + copa 3)
        public static final double FOREST_OAK_CHANCE = 0.25; // Na floresta, parte das árvores são carvalhos
    }
}
