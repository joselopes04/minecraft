package jogo.gameobject.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jogo.framework.world.WorldQuery;
import org.junit.jupiter.api.Test;

/** updateAI() polimórfico entre inimigos (issue #110): o BabyZombie não se comporta como o Zombie. */
class EnemyAITest {

    private static final WorldQuery FLAT = (x, z) -> 0; // chão plano: os pés ficam em y = 1

    private static Zombie victimAt(float z) {
        Zombie victim = new Zombie(); // qualquer Character serve de vítima
        victim.setPosition(0.5f, 1f, z);
        return victim;
    }

    private static void tick(Zombie enemy, Character victim, int frames, float tpf) {
        for (int i = 0; i < frames; i++) enemy.updateAI(tpf, victim, FLAT);
    }

    @Test
    void zombieAndaEmLinhaReta() {
        Zombie zombie = new Zombie();
        zombie.setPosition(0.5f, 1f, 0.5f);
        tick(zombie, victimAt(10.5f), 10, 0.05f);

        assertEquals(0.5f, zombie.getPosition().x, 1e-4f);
        assertTrue(zombie.getPosition().z > 0.5f);
    }

    @Test
    void babyZombieAndaEmZiguezague() {
        BabyZombie baby = new BabyZombie();
        baby.setPosition(0.5f, 1f, 0.5f);
        tick(baby, victimAt(10.5f), 10, 0.05f);

        assertNotEquals(0.5f, baby.getPosition().x, 1e-3f);
        assertTrue(baby.getPosition().z > 0.5f);
    }

    @Test
    void babyZombieSaltaQuandoEstaPerto() {
        BabyZombie baby = new BabyZombie();
        baby.setPosition(0.5f, 1f, 0.5f);
        Zombie victim = victimAt(3.5f);

        tick(baby, victim, 2, 0.05f);
        assertTrue(baby.getPosition().y > 1f, "devia estar no ar");

        tick(baby, victim, 50, 0.02f);
        assertEquals(1f, baby.getPosition().y, 1e-4f, "devia ter aterrado");
        assertTrue(victim.getPosition().z - baby.getPosition().z < 2f, "o salto devia aproximá-lo");
    }

    @Test
    void babyZombieNaoPassaPorCimaDaVitima() {
        BabyZombie baby = new BabyZombie();
        baby.setPosition(0.5f, 1f, 0.5f);
        Zombie victim = victimAt(2.7f); // perto: um salto completo (~2.5 m) passava-lhe por cima

        for (int i = 0; i < 60; i++) {
            baby.updateAI(0.02f, victim, FLAT);
            assertTrue(baby.getPosition().z < victim.getPosition().z, "passou por cima da vítima");
        }
    }

    @Test
    void zombieNaoSalta() {
        Zombie zombie = new Zombie();
        zombie.setPosition(0.5f, 1f, 0.5f);
        Zombie victim = victimAt(3.5f);

        for (int i = 0; i < 10; i++) {
            zombie.updateAI(0.05f, victim, FLAT);
            assertEquals(1f, zombie.getPosition().y, 1e-4f);
        }
    }
}
