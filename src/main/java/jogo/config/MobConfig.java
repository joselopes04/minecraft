package jogo.config;

import java.util.List;

// Parâmetros dos NPCs (inimigos e aliados)
public final class MobConfig {
    private MobConfig() {} // só constantes: não se instancia


    // Configurações padrão para o comportamento de wandering (todos os NPCs)
    public static final class Npc {
        private Npc() {}
        public static final float DEFAULT_WANDER_SPEED = 2.0f;
        public static final float DEFAULT_WANDER_RADIUS = 3.5f;
        public static final float DEFAULT_MAX_JUMP = 1.5f;
        public static final float MIN_WANDER_WAIT = 2.0f;
        public static final float MAX_WANDER_WAIT = 5.0f;
    }

    public static final class Enemy {
        private Enemy() {}
        public static final float KNOCKBACK_HORIZONTAL = 9f;  // velocidade horizontal do empurrão (m/s)
        public static final float KNOCKBACK_VERTICAL = 3.75f; // velocidade do saltinho (m/s)
    }

    public static final class Zombie {
        private Zombie() {}
        public static final int MAX_HEALTH = 100;
        public static final int ATTACK_DAMAGE = 10;
        public static final float ATTACK_RANGE = 1.6f;
        public static final float ATTACK_COOLDOWN = 1f;
        public static final float DETECT_DIST = 150f; // distância a que começa a perseguir
        public static final float LOSE_DIST = 200f; // distância a que desiste da perseguição
        public static final float CHASE_SPEED = 3f;
        public static final float MIN_GROAN_INTERVAL = 3.0f;
        public static final float MAX_GROAN_INTERVAL = 12.0f;
        public static final float ALLY_DETECT_DIST = 10f; // distância a que um aliado (villager ou cão domado) passa a ser alvo
    }

    public static final class BabyZombie {
        private BabyZombie() {}
        public static final float CHASE_SPEED = 4.5f;
        public static final int ATTACK_DAMAGE = 5;        // metade do zombie normal
        public static final float ATTACK_COOLDOWN = 0.8f; // ataca mais depressa
        public static final float ZIGZAG_ANGLE = 0.6f;    // desvio máximo do ziguezague (radianos)
        public static final float ZIGZAG_FREQ = 4f;       // rapidez do ziguezague (radianos por segundo)
        public static final float LEAP_DIST = 4f;         // distância a que salta para cima da vítima
        public static final float LEAP_COOLDOWN = 3f;     // segundos entre saltos
        public static final float LEAP_HORIZONTAL = 25f;  // impulso horizontal máximo do salto (avança até ~2.5 m)
        public static final float LEAP_STOP_SHORT = 1f;   // aterra a esta distância da vítima (não passa por cima dela)
        public static final float LEAP_VERTICAL = 6f;     // impulso vertical do salto
    }

    // Aliados (villager, cão...): comportamento de seguir o jogador
    public static final class Ally {
        private Ally() {}
        public static final float FOLLOW_SPEED = 6.5f;
        public static final float START_FOLLOW_DIST = 10f;
        public static final float STOP_DIST = 2f;
        public static final float TELEPORT_DIST = 40f;
    }

    public static final class Dog {
        private Dog() {}
        public static final int MAX_HEALTH = 80;
        public static final int ATTACK_DAMAGE = 15;
        public static final float ATTACK_RANGE = 1.6f;
        public static final float ATTACK_COOLDOWN = 0.8f;
        public static final float CHASE_SPEED = 7f;
        public static final float DETECT_DIST = 12f; // zombies a esta distância do jogador são atacados
        public static final float KNOCKBACK_H = 6f;
        public static final float KNOCKBACK_V = 3f;
    }

    public static final class Villager {
        private Villager() {}
        public static final int MAX_HEALTH = 60;
        public static final int HEAL = 10; // vida curada ao interagir com um villager
        public static final float FLEE_DIST = 8f; // distância a que começa a fugir de um zombie
        public static final float FLEE_SPEED = 3.4f;
        // Ângulos (radianos) tentados pelo villager ao fugir; List.of é imutável, ao contrário de um array
        public static final List<Float> FLEE_ANGLES = List.of(0f, 0.785f, -0.785f, 1.571f, -1.571f);
    }
}
