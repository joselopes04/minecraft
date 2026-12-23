package jogo.inventory;

import static jogo.inventory.PlayerInventoryLayout.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import jogo.gameobject.character.Player;

/** O layout do inventário pessoal é contíguo, e as constantes de Player são aliases com os mesmos valores. */
class PlayerInventoryLayoutTest {

    @Test
    void slotsSaoContiguos() {
        assertEquals(INV_SIZE, CRAFT_GRID_START);                       // a grelha vem logo a seguir ao inventário
        assertEquals(CRAFT_RESULT_SLOT, CRAFT_GRID_START + CRAFT_GRID_SIZE);
        assertEquals(ARMOR_SLOT_START, CRAFT_RESULT_SLOT + 1);
        assertEquals(PERSONAL_INV_TOTAL_SIZE, ARMOR_SLOT_START + ARMOR_SLOT_COUNT);
        assertEquals(PERSONAL_INV_TOTAL_SIZE, BOOTS_SLOT + 1);
    }

    @Test
    void armaduraPorOrdem() {
        assertEquals(ARMOR_SLOT_START, HELMET_SLOT);
        assertEquals(HELMET_SLOT + 1, CHESTPLATE_SLOT);
        assertEquals(CHESTPLATE_SLOT + 1, LEGGINGS_SLOT);
        assertEquals(LEGGINGS_SLOT + 1, BOOTS_SLOT);
        assertEquals(ARMOR_SLOT_START + ARMOR_SLOT_COUNT - 1, BOOTS_SLOT); // as botas são o último slot de armadura
    }

    @Test
    void aliasesDePlayerTemOsMesmosValores() {
        assertEquals(HOTBAR_SIZE, Player.HOTBAR_SIZE);
        assertEquals(INV_SIZE, Player.INV_SIZE);
        assertEquals(CRAFT_GRID_START, Player.CRAFT_GRID_START);
        assertEquals(CRAFT_RESULT_SLOT, Player.CRAFT_RESULT_SLOT);
        assertEquals(ARMOR_SLOT_START, Player.ARMOR_SLOT_START);
        assertEquals(HELMET_SLOT, Player.HELMET_SLOT);
        assertEquals(CHESTPLATE_SLOT, Player.CHESTPLATE_SLOT);
        assertEquals(LEGGINGS_SLOT, Player.LEGGINGS_SLOT);
        assertEquals(BOOTS_SLOT, Player.BOOTS_SLOT);
        assertEquals(PERSONAL_INV_TOTAL_SIZE, Player.PERSONAL_INV_TOTAL_SIZE);
    }
}
