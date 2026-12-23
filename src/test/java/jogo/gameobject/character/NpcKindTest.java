package jogo.gameobject.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Factory dos NPCs usada ao carregar o save (issue #98). */
class NpcKindTest {

    @Test
    void criaAClasseCerta() {
        assertInstanceOf(Dog.class, NpcKind.DOG.create());
        assertInstanceOf(Villager.class, NpcKind.VILLAGER.create());
        assertEquals(Zombie.class, NpcKind.ZOMBIE.create().getClass());
        assertInstanceOf(BabyZombie.class, NpcKind.BABY_ZOMBIE.create());
        assertInstanceOf(ZombieVillager.class, NpcKind.ZOMBIE_VILLAGER.create());
    }

    @Test
    void cadaNpcDevolveOSeuTipo() {
        for (NpcKind kind : NpcKind.values()) {
            assertEquals(kind, kind.create().getKind());
            assertEquals(kind, NpcKind.fromSaved(kind.name())); // ida e volta pelo save
        }
    }

    @Test
    void aceitaOFormatoDosSavesAntigos() {
        assertEquals(NpcKind.BABY_ZOMBIE, NpcKind.fromSaved("jogo.gameobject.character.BabyZombie"));
        assertEquals(NpcKind.DOG, NpcKind.fromSaved(Dog.class.getName()));
    }

    @Test
    void recusaTiposDesconhecidos() {
        assertNull(NpcKind.fromSaved(null));
        assertNull(NpcKind.fromSaved("x"));
        assertNull(NpcKind.fromSaved("java.lang.Thread"));
        assertNull(NpcKind.fromSaved("outro.pacote.Zombie"));
    }
}
