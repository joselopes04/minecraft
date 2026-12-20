package jogo;

public class WorldConfig {

    public static final class Terrain {
        public static final long SEED = 1; // seed para geração do terreno
        public static final int HEIGHT = 256; // altura máxima do terreno em blocos
        public static final int SPAWN_LEVEL = 80; // nível de spawn recomendado
        public static final int RENDER_DISTANCE = 14; // raio de colunas visíveis à volta do jogador (8 × 16 = 128 blocos)
        public static final int COLUMNS_PER_FRAME = 2; // colunas geradas / construídas por frame (evita engasgos)
    }
}
