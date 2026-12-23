package jogo.gameobject.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jogo.framework.math.Vec3;
import org.junit.jupiter.api.Test;

/** Ataque corpo a corpo partilhado por inimigos e cão (#118). */
class MeleeAttackTest {

    private final MeleeAttack melee = new MeleeAttack(10, 1.5f, 1f, 0f, 0f);

    @Test
    void soAtacaAoAlcance() {
        assertTrue(melee.canAttack(1.5f));
        assertFalse(melee.canAttack(1.6f));
    }

    @Test
    void golpeTiraVidaERecomecaCooldown() {
        Zombie target = new Zombie();
        target.setPosition(0f, 1f, 1f);
        int before = target.getHealth();

        melee.hit(new Vec3(0f, 1f, 0f), target);
        assertEquals(before - 10, target.getHealth());
        assertFalse(melee.canAttack(1f), "devia estar em cooldown");

        melee.tick(0.5f);
        assertFalse(melee.canAttack(1f));
        melee.tick(0.5f);
        assertTrue(melee.canAttack(1f));
    }
}
