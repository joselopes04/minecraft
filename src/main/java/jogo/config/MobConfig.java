package jogo.config;

import java.util.List;

/**
 * Parâmetros dos NPCs (inimigos e aliados). Só tem constantes, agrupadas por tipo de NPC.
 */
public final class MobConfig {
    private MobConfig() {} // só constantes: não se instancia


    /** Configurações padrão para o comportamento de wandering (todos os NPCs). */
    public static final class Npc {
        private Npc() {}
        /** Velocidade a passear (m/s). */
        public static final float DEFAULT_WANDER_SPEED = 2.0f;
        /** Raio (em blocos) à volta da posição atual onde escolhe o próximo destino. */
        public static final float DEFAULT_WANDER_RADIUS = 3.5f;
        /** Desnível máximo (em blocos) que consegue subir de um salto. */
        public static final float DEFAULT_MAX_JUMP = 1.5f;
        /** Espera mínima (segundos) entre dois passeios. */
        public static final float MIN_WANDER_WAIT = 2.0f;
        /** Espera máxima (segundos) entre dois passeios. */
        public static final float MAX_WANDER_WAIT = 5.0f;
        /** Diferença de altura máxima (m) entre os pés do atacante e os da vítima para o ataque corpo a corpo acertar. */
        public static final float ATTACK_MAX_HEIGHT_DIFF = 1.5f;
        /** Altura dos olhos de um NPC acima dos pés (m), usada na linha de vista. */
        public static final float NPC_EYE_HEIGHT = 1.5f;
        /** Passo (m) com que a linha de vista é percorrida. */
        public static final float LINE_OF_SIGHT_STEP = 0.25f;
    }

    /** Parâmetros comuns a todos os inimigos. */
    public static final class Enemy {
        private Enemy() {}
        /** Velocidade horizontal do empurrão ao levar dano (m/s). */
        public static final float KNOCKBACK_HORIZONTAL = 9f;
        /** Velocidade do saltinho ao levar dano (m/s). */
        public static final float KNOCKBACK_VERTICAL = 3.75f;
    }

    /** Parâmetros do zombie adulto. */
    public static final class Zombie {
        private Zombie() {}
        /** Vida máxima. */
        public static final int MAX_HEALTH = 100;
        /** Dano de cada ataque. */
        public static final int ATTACK_DAMAGE = 10;
        /** Distância (m) a que consegue atacar. */
        public static final float ATTACK_RANGE = 1.6f;
        /** Segundos entre ataques. */
        public static final float ATTACK_COOLDOWN = 1f;
        /** Distância a que começa a perseguir. */
        public static final float DETECT_DIST = 150f;
        /** Distância a que desiste da perseguição. */
        public static final float LOSE_DIST = 200f;
        /** Velocidade a perseguir (m/s). */
        public static final float CHASE_SPEED = 3f;
        /** Intervalo mínimo (segundos) entre grunhidos. */
        public static final float MIN_GROAN_INTERVAL = 3.0f;
        /** Intervalo máximo (segundos) entre grunhidos. */
        public static final float MAX_GROAN_INTERVAL = 12.0f;
        /** Distância a que um aliado (villager ou cão domado) passa a ser alvo. */
        public static final float ALLY_DETECT_DIST = 10f;
    }

    /** Parâmetros do zombie bebé (mais rápido, salta para cima da vítima). */
    public static final class BabyZombie {
        private BabyZombie() {}
        /** Velocidade a perseguir (m/s). */
        public static final float CHASE_SPEED = 4.5f;
        /** Dano de cada ataque: metade do zombie normal. */
        public static final int ATTACK_DAMAGE = 5;
        /** Segundos entre ataques: ataca mais depressa. */
        public static final float ATTACK_COOLDOWN = 0.8f;
        /** Desvio máximo do ziguezague (radianos). */
        public static final float ZIGZAG_ANGLE = 0.6f;
        /** Rapidez do ziguezague (radianos por segundo). */
        public static final float ZIGZAG_FREQ = 4f;
        /** Distância a que salta para cima da vítima. */
        public static final float LEAP_DIST = 4f;
        /** Segundos entre saltos. */
        public static final float LEAP_COOLDOWN = 3f;
        /** Impulso horizontal máximo do salto (avança até ~2.5 m). */
        public static final float LEAP_HORIZONTAL = 25f;
        /** Aterra a esta distância da vítima (não passa por cima dela). */
        public static final float LEAP_STOP_SHORT = 1f;
        /** Impulso vertical do salto. */
        public static final float LEAP_VERTICAL = 6f;
    }

    /** Aliados (villager, cão...): comportamento de seguir o jogador. */
    public static final class Ally {
        private Ally() {}
        /** Velocidade a seguir o jogador (m/s). */
        public static final float FOLLOW_SPEED = 6.5f;
        /** Distância ao jogador a partir da qual começa a segui-lo. */
        public static final float START_FOLLOW_DIST = 10f;
        /** Distância ao jogador a que pára de andar. */
        public static final float STOP_DIST = 2f;
        /** Distância ao jogador a partir da qual é teletransportado para junto dele. */
        public static final float TELEPORT_DIST = 40f;
    }

    /** Parâmetros do cão (aliado que ataca zombies). */
    public static final class Dog {
        private Dog() {}
        /** Vida máxima. */
        public static final int MAX_HEALTH = 80;
        /** Dano de cada ataque. */
        public static final int ATTACK_DAMAGE = 15;
        /** Distância (m) a que consegue atacar. */
        public static final float ATTACK_RANGE = 1.6f;
        /** Segundos entre ataques. */
        public static final float ATTACK_COOLDOWN = 0.8f;
        /** Velocidade a perseguir um zombie (m/s). */
        public static final float CHASE_SPEED = 7f;
        /** Zombies a esta distância do jogador são atacados. */
        public static final float DETECT_DIST = 12f;
        /** Velocidade horizontal do empurrão que dá ao zombie (m/s). */
        public static final float KNOCKBACK_HORIZONTAL = 6f;
        /** Velocidade vertical do empurrão que dá ao zombie (m/s). */
        public static final float KNOCKBACK_VERTICAL = 3f;
    }

    /** Parâmetros do villager (aliado que cura o jogador e foge dos zombies). */
    public static final class Villager {
        private Villager() {}
        /** Vida máxima. */
        public static final int MAX_HEALTH = 60;
        /** Vida curada ao interagir com um villager. */
        public static final int HEAL_AMOUNT = 10;
        /** Distância a que começa a fugir de um zombie. */
        public static final float FLEE_DIST = 8f;
        /** Velocidade a fugir (m/s). */
        public static final float FLEE_SPEED = 3.4f;
        /** Ângulos (radianos) tentados pelo villager ao fugir; List.of é imutável, ao contrário de um array. */
        public static final List<Float> FLEE_ANGLES = List.of(0f, 0.785f, -0.785f, 1.571f, -1.571f);
    }
}
