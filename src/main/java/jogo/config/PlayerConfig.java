package jogo.config;

/**
 * Parâmetros do jogador: movimento, física, combate e interação.
 */
public final class PlayerConfig {
    private PlayerConfig() {} // só constantes: não se instancia


    /** Movimento, salto e flutuação em líquidos. */
    public static final class Movement {
        private Movement() {}
        /** Velocidade a andar (m/s). */
        public static final float MOVE_SPEED = 4.5f;
        /** Multiplicador da velocidade a correr. */
        public static final float SPRINT_MULTIPLIER = 1.5f;
        /** Graus de rotação da câmara por unidade analógica do rato. */
        public static final float MOUSE_SENSITIVITY = 30f;
        /** Altura dos olhos (câmara) acima dos pés, em metros. */
        public static final float EYE_HEIGHT = 1.7f;
        /** Segundos entre saltos, para evitar o double jump. */
        public static final float JUMP_COOLDOWN_TIME = 0.20f;
        /** Velocidade vertical máxima para o jogador poder saltar. */
        public static final float MAX_VERTICAL_SPEED_TO_JUMP = 2.4f;
        /** Impulso do salto em terra (8.4 m/s * 80 kg), antes era 540. */
        public static final float JUMP_FORCE = 670f;
        /** Impulso de cada braçada para cima na água. */
        public static final float WATER_JUMP_FORCE = 500f;

        // Flutuar em líquidos (manter espaço)
        /** Profundidade dos pés a flutuar: a cabeça fica de fora. */
        public static final float FLOAT_DEPTH = 1.3f;
        /** Folga para continuar a flutuar à superfície. */
        public static final float FLOAT_MARGIN = 0.15f;
        /** Velocidade de subida a flutuar (m/s). */
        public static final float FLOAT_MAX_SPEED = 3f;
        /** Velocidade de subida contra a margem, para conseguir sair do líquido. */
        public static final float FLOAT_CLIMB_SPEED = 5f;
    }

    /** Física do corpo do jogador. */
    public static final class Physics {
        private Physics() {}
        /** Gravidade em terra estilo Minecraft (~1.25 blocos de salto, ~0.6s no ar). */
        public static final float GRAVITY_GROUND_Y = -28f;
        /** Gravidade na água. */
        public static final float GRAVITY_WATER_Y = -12f;
        /** Massa do PlayerCharacterControl (kg). */
        public static final float PLAYER_MASS = 80f;
        /** Metade da largura da caixa de colisão (0.6 x 1.8 x 0.6). */
        public static final float PLAYER_HALF_WIDTH = 0.3f;
        /** Altura total da caixa de colisão. */
        public static final float PLAYER_HEIGHT = 1.8f;
        /** Duração do empurrão ao levar dano (segundos). */
        public static final float KNOCKBACK_DURATION = 0.25f;
    }

    /** Vida, armadura e dano do jogador. */
    public static final class Combat {
        private Combat() {}
        /** Vida máxima. */
        public static final int MAX_HEALTH = 100;
        /** Percentagem máxima de dano que a armadura pode absorver. */
        public static final float MAX_ARMOR_REDUCTION = 0.8f;
        /** Defesa total que corresponde à redução máxima (ex.: conjunto completo de diamante). */
        public static final float FULL_ARMOR_DEFENSE = 40f;
        /** Dano de um murro sem ferramenta. */
        public static final int HAND_DAMAGE = 5;
    }

    /**
     * Alcances de interação. São diferentes de propósito: a tecla E (NPCs, baús, mesas) chega a 5.5 m,
     * e partir/colocar blocos, atacar e usar baldes chega a 6 m.
     */
    public static final class Interaction {
        private Interaction() {}
        /** Alcance máximo do raio de interação (tecla E) em metros. */
        public static final float REACH = 5.5f;
        /** Alcance para partir/colocar blocos, atacar e usar baldes, em metros. */
        public static final float BREAK_REACH = 6f;
    }
}
