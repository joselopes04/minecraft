package jogo.config;

// Este ficheiro contém constantes gerais do mundo: ciclo dia/noite, spawns, dimensões e crafting
public final class WorldConfig {
    private WorldConfig() {} // só constantes: não se instancia

    public static final class DayNight {
        private DayNight() {}
        public static final float CYCLE_SECONDS = 300f; // Duração do ciclo dia e noite 5min
        public static final float MIN_BRIGHTNESS = 0.05f; // luminosidade mínima
        public static final float NIGHT_THRESHOLD = 0.25f; // abaixo disto é noite
        // Cor do céu de dia (r, g, b); o DayNightAppState escurece-a com a luminosidade
        public static final float SKY_DAY_R = 0.6f, SKY_DAY_G = 0.75f, SKY_DAY_B = 1f;
    }

    public static final class Spawning {
        private Spawning() {}
        public static final float INTERVAL = 7f; // segundos entre spawns na primeira noite
        public static final float DIFFICULTY_FACTOR = 0.85f; // intervalo × 0.85 por cada dia que passa
        public static final float MIN_INTERVAL = 1.5f; // intervalo mínimo
        public static final float BABY_CHANCE = 0.1f; //taxa de spawn dos BabyZombies
        public static final float MIN_DIST = 24f; // distância mínima ao jogador
        public static final float MAX_DIST = 100f; // distância máxima ao jogador
        public static final float DESPAWN_DIST = 400f; // mobs a esta distância (ou mais) do jogador desaparecem
        public static final int ATTEMPTS = 6; // tentativas para encontrar chão válido
        public static final float ALLY_INTERVAL = 25f; // segundos entre spawns de villagers (e de cães) durante o dia
    }

    public static final class Lava {
        private Lava() {}
        public static final int DAMAGE = 10; // vida perdida de cada vez que a lava queima
        public static final float DAMAGE_INTERVAL = 0.5f; // segundos entre queimaduras
    }

    public static final class World {
        private World() {}
        public static final long SEED = 222; // seed para geração do terreno
        public static final int HEIGHT = 256; // altura máxima do terreno em blocos
        public static final int SPAWN_LEVEL = 80; // Altura z onde o jogador vai nascer
        public static final int RENDER_DISTANCE = 18; // Distância de renderização
        public static final int COLUMNS_PER_FRAME = 2; // colunas geradas / construídas por frame (evita engasgos)
    }

    public static final class Items {
        private Items() {}
        public static final float DESPAWN_SECONDS = 300f; // itens no chão desaparecem ao fim de 5 min
        public static final int MAX_DROPPED = 200; // limite; ao largar mais um, sai o mais antigo
        public static final float MERGE_DIST = 1f; // pilhas iguais a menos disto (em blocos) juntam-se numa só
        public static final float MERGE_INTERVAL = 0.5f; // segundos entre verificações de junção
    }

    public static final class Crafting {
        private Crafting() {}
        public static final float SMELT_TIME_SECONDS = 5.0f; // Tempo para fundir 1 unidade
    }
}
