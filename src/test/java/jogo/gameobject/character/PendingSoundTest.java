package jogo.gameobject.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Som pendente dos NPCs (#118). */
class PendingSoundTest {

    @Test
    void consumirLimpa() {
        PendingSound sound = new PendingSound();
        sound.set("a.ogg");
        assertEquals("a.ogg", sound.consume());
        assertNull(sound.consume());
    }

    @Test
    void setIfEmptyNaoTapaOutroSom() {
        PendingSound sound = new PendingSound();
        sound.set("attack.ogg");
        sound.setIfEmpty("groan.ogg");
        assertEquals("attack.ogg", sound.consume());

        sound.setIfEmpty("groan.ogg");
        assertEquals("groan.ogg", sound.consume());
    }

    @Test
    void npcMortoNaoFazSom() {
        Dog dog = new Dog();
        dog.onHit(); // o cão chora
        dog.hit(dog.getMaxHealth(), 0f, 0f, 0f, 0f);
        assertNull(dog.consumeSoundPath());
    }
}
