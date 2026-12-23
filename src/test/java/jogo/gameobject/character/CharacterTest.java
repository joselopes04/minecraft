package jogo.gameobject.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jogo.config.MobConfig;

/** Vida entre 0 e o máximo, e dano polimórfico entre Zombie e BabyZombie (issue #83). */
class CharacterTest {

    // Vítima perto de quem ataca, para o golpe acertar
    private static Character victim() {
        Zombie v = new Zombie(); // qualquer Character serve de vítima
        v.setPosition(0.5f, 1f, 0.5f);
        return v;
    }

    @Test
    void setHealthFicaEntreZeroEOMaximo() {
        Character c = new Zombie();
        c.setHealth(c.getMaxHealth() + 50);
        assertEquals(c.getMaxHealth(), c.getHealth());
        c.setHealth(-10);
        assertEquals(0, c.getHealth());
    }

    @Test
    void danoGrandeDeixaAZeroEMorto() {
        Character c = new Zombie();
        c.takeDamage(c.getMaxHealth() * 10);
        assertEquals(0, c.getHealth());
        assertTrue(c.isDead());
        assertFalse(c.isAlive());
    }

    @Test
    void curarNaoPassaDoMaximo() {
        Character c = new Zombie();
        c.takeDamage(10);
        c.heal(1000);
        assertEquals(c.getMaxHealth(), c.getHealth());
    }

    @Test
    void valoresNegativosNaoMudamAVida() {
        Character c = new Zombie();
        c.takeDamage(20);
        int before = c.getHealth();
        c.takeDamage(-5);
        c.heal(-5);
        assertEquals(before, c.getHealth());
    }

    @Test
    void mortoNaoSeCura() {
        Character c = new Zombie();
        c.takeDamage(c.getMaxHealth());
        c.heal(10);
        assertEquals(0, c.getHealth());
    }

    // O mesmo attack() herdado de Enemy, mas cada subclasse traz o seu dano
    @Test
    void babyZombieFazMenosDanoQueZombie() {
        Enemy[] enemies = { new Zombie(), new BabyZombie() };
        int[] lost = new int[enemies.length];
        for (int i = 0; i < enemies.length; i++) {
            enemies[i].setPosition(0.5f, 1f, 0.5f);
            Character v = victim();
            int before = v.getHealth();
            enemies[i].attack(v);
            lost[i] = before - v.getHealth();
        }

        assertEquals(MobConfig.Zombie.ATTACK_DAMAGE, lost[0]);
        assertEquals(MobConfig.BabyZombie.ATTACK_DAMAGE, lost[1]);
        assertTrue(lost[1] < lost[0]);
    }
}
