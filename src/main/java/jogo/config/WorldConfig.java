package jogo.config;

/**
 * Constantes gerais do mundo: ciclo dia/noite, spawns, dimensões e crafting.
 */
public final class WorldConfig {
    private WorldConfig() {} // só constantes: não se instancia

    /** Ciclo dia/noite e cor do céu. */
    public static final class DayNight {
        private DayNight() {}
        /** Duração do ciclo dia e noite (5 min). */
        public static final float CYCLE_SECONDS = 300f;
        /** Luminosidade mínima. */
        public static final float MIN_BRIGHTNESS = 0.05f;
        /** Abaixo desta luminosidade é noite. */
        public static final float NIGHT_THRESHOLD = 0.25f;
        /** Cor do céu de dia (r, g, b); o DayNightAppState escurece-a com a luminosidade. */
        public static final float SKY_DAY_R = 0.6f, SKY_DAY_G = 0.75f, SKY_DAY_B = 1f;
    }

    /** Aparecimento (e desaparecimento) de inimigos e aliados. */
    public static final class Spawning {
        private Spawning() {}
        /** Segundos entre spawns na primeira noite. */
        public static final float ZOMBIE_INTERVAL = 7f;
        /** Intervalo × 0.85 por cada dia que passa. */
        public static final float DIFFICULTY_FACTOR = 0.85f;
        /** Intervalo mínimo entre spawns (segundos). */
        public static final float MIN_INTERVAL = 1.5f;
        /** Taxa de spawn dos BabyZombies. */
        public static final float BABY_CHANCE = 0.1f;
        /** Distância mínima ao jogador. */
        public static final float MIN_DIST = 24f;
        /** Distância máxima ao jogador. */
        public static final float MAX_DIST = 100f;
        /** Mobs a esta distância (ou mais) do jogador desaparecem. */
        public static final float DESPAWN_DIST = 400f;
        /** Tentativas para encontrar chão válido. */
        public static final int ATTEMPTS = 6;
        /** Segundos entre spawns de villagers (e de cães) durante o dia. */
        public static final float ALLY_INTERVAL = 25f;
    }

    /** Dano da lava. */
    public static final class Lava {
        private Lava() {}
        /** Vida perdida de cada vez que a lava queima. */
        public static final int DAMAGE = 10;
        /** Segundos entre queimaduras. */
        public static final float DAMAGE_INTERVAL = 0.5f;
    }

    /** Dimensões, seed e distância de renderização do mundo. */
    public static final class World {
        private World() {}
        /** Seed para geração do terreno. */
        public static final long SEED = 222;
        /** Altura máxima do terreno em blocos. */
        public static final int HEIGHT = 256;
        /** Altura onde o jogador vai nascer. */
        public static final int SPAWN_LEVEL = 80;
        /** Distância de renderização (em chunks). */
        public static final int RENDER_DISTANCE = 18;
        /** Colunas geradas / construídas por frame (evita engasgos). */
        public static final int COLUMNS_PER_FRAME = 2;
    }

    /** Itens largados no chão. */
    public static final class Items {
        private Items() {}
        /** Itens no chão desaparecem ao fim de 5 min. */
        public static final float DESPAWN_SECONDS = 300f;
        /** Limite de itens no chão; ao largar mais um, sai o mais antigo. */
        public static final int MAX_DROPPED = 200;
        /** Pilhas iguais a menos disto (em blocos) juntam-se numa só. */
        public static final float MERGE_DIST = 1f;
        /** Segundos entre verificações de junção. */
        public static final float MERGE_INTERVAL = 0.5f;
    }

    /** Crafting e fornalha. */
    public static final class Crafting {
        private Crafting() {}
        /** Tempo para fundir 1 unidade (segundos). */
        public static final float SMELT_TIME_SECONDS = 5.0f;
    }
}
