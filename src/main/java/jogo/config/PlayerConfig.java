package jogo.config;

// Parâmetros do jogador: movimento, física, combate e interação
public final class PlayerConfig {
    private PlayerConfig() {} // só constantes: não se instancia


    public static final class Movement {
        private Movement() {}
        public static final float MOVE_SPEED = 4.5f; // m/s
        public static final float SPRINT_MULTIPLIER = 1.5f;
        public static final float MOUSE_SENSITIVITY = 30f; // degrees per mouse analog unit
        public static final float EYE_HEIGHT = 1.7f;
        public static final float JUMP_COOLDOWN_TIME = 0.20f; // Evitar o double jump
        public static final float MAX_VERTICAL_SPEED_TO_JUMP = 2.4f; // Velocidade vertical para o jogador poder saltar
        public static final float JUMP_FORCE = 670f; // impulso do salto em terra (8.4 m/s * 80 kg), antes era 540
        public static final float WATER_JUMP_FORCE = 500f; // impulso de cada braçada para cima na água

        // Flutuar em líquidos (manter espaço)
        public static final float FLOAT_DEPTH = 1.3f;      // profundidade dos pés a flutuar: a cabeça fica de fora
        public static final float FLOAT_MARGIN = 0.15f;    // folga para continuar a flutuar à superfície
        public static final float FLOAT_MAX_SPEED = 3f;    // velocidade de subida (m/s)
        public static final float FLOAT_CLIMB_SPEED = 5f;  // subida contra a margem, para conseguir sair do líquido
    }

    public static final class Physics {
        private Physics() {}
        public static final float GRAVITY_GROUND_Y = -28f; // gravidade em terra estilo Minecraft (~1.25 blocos de salto, ~0.6s no ar)
        public static final float GRAVITY_WATER_Y = -12f;  // gravidade na água
        public static final float PLAYER_MASS = 80f;          // massa do PlayerCharacterControl
        public static final float PLAYER_HALF_WIDTH = 0.3f;   // metade da largura da caixa (0.6 x 1.8 x 0.6)
        public static final float PLAYER_HEIGHT = 1.8f;       // altura total da caixa de colisão
        public static final float KNOCKBACK_DURATION = 0.25f; // segundos
    }

    public static final class Combat {
        private Combat() {}
        public static final int MAX_HEALTH = 100;
        /** Percentagem máxima de dano que a armadura pode absorver. */
        public static final float MAX_ARMOR_REDUCTION = 0.8f;
        /** Defesa total que corresponde à redução máxima (ex.: conjunto completo de diamante). */
        public static final float FULL_ARMOR_DEFENSE = 40f;
        public static final int HAND_DAMAGE = 5;      // dano de um murro sem ferramenta
    }

    public static final class Interaction {
        private Interaction() {}
        // Os dois alcances são diferentes de propósito: a tecla E (NPCs, baús, mesas) chega a 5.5 m,
        // e partir/colocar blocos, atacar e usar baldes chega a 6 m.
        public static final float REACH = 5.5f; // Alcance máximo do raio de interação (tecla E) em metros
        public static final float BREAK_REACH = 6f;   // alcance para partir/colocar blocos, atacar e usar baldes
    }
}
