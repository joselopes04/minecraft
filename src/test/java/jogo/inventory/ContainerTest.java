package jogo.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jogo.gameobject.item.FamilyItem;
import jogo.gameobject.item.Item;
import jogo.voxel.StonePart;
import jogo.voxel.StoneType;
import jogo.voxel.WoodPart;
import jogo.voxel.WoodType;

/** Empilhamento, limite da pilha e inventário cheio no Container.addItem (issue #83). */
class ContainerTest {

    private static Item stone(int qty) {
        return new FamilyItem<>(StoneType.STONE, StonePart.RAW, qty);
    }

    private static Item log(int qty) {
        return new FamilyItem<>(WoodType.OAK, WoodPart.LOG, qty);
    }

    private static Container container(int size) {
        return new Container(ContainerKind.CHEST, "Baú", size);
    }

    @Test
    void juntaAPilhaExistenteAntesDeUsarUmSlotVazio() {
        Container c = container(3);
        c.setItem(1, stone(10));

        assertTrue(c.addItem(stone(5)));

        assertNull(c.getItem(0));
        assertEquals(15, c.getItem(1).getQuantity());
    }

    @Test
    void naoJuntaItensDiferentes() {
        Container c = container(3);
        Item pile = stone(10);
        c.setItem(0, pile);

        Item wood = log(5);
        assertTrue(c.addItem(wood));

        assertEquals(10, c.getItem(0).getQuantity());
        assertSame(wood, c.getItem(1));
    }

    // Um Item nunca passa do máximo (o construtor corta), por isso o excesso vem de juntar a uma pilha quase cheia
    @Test
    void oQuePassaDoLimiteDaPilhaVaiParaOutroSlot() {
        Container c = container(3);
        int max = stone(1).getMaxStackSize();
        c.setItem(0, stone(max - 4));

        assertTrue(c.addItem(stone(10)));

        assertEquals(max, c.getItem(0).getQuantity());
        assertEquals(6, c.getItem(1).getQuantity());
        assertNull(c.getItem(2));
    }

    @Test
    void inventarioCheioDevolveFalseEORestoFicaNoItem() {
        Container c = container(2);
        int max = stone(1).getMaxStackSize();
        c.setItem(0, stone(max));
        c.setItem(1, stone(max - 3));

        Item extra = stone(10);
        assertFalse(c.addItem(extra));

        assertEquals(max, c.getItem(1).getQuantity()); // encheu o que havia
        assertEquals(7, extra.getQuantity());          // o resto não coube
    }

    @Test
    void inventarioCheioDeOutrosItensNaoMexeNoItem() {
        Container c = container(1);
        c.setItem(0, log(1));

        Item extra = stone(10);
        assertFalse(c.addItem(extra));
        assertEquals(10, extra.getQuantity());
    }

    @Test
    void slotLimitIgnoraOsSlotsSeguintes() {
        Container c = container(3);
        c.setItem(0, log(1));

        assertFalse(c.addItem(stone(5), 1));
        assertNull(c.getItem(1));
    }

    @Test
    void nuloOuQuantidadeZeroNaoEntra() {
        Container c = container(3);
        assertFalse(c.addItem(null));
        assertFalse(c.addItem(stone(0)));
        assertTrue(c.isEmpty());
    }
}
