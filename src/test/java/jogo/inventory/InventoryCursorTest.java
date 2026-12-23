package jogo.inventory;

import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jogo.gameobject.item.ArmorItem;
import jogo.gameobject.item.ArmorMaterial;
import jogo.gameobject.item.ArmorType;
import jogo.gameobject.item.FamilyItem;
import jogo.gameobject.item.Item;
import jogo.voxel.StonePart;
import jogo.voxel.StoneType;
import jogo.voxel.WoodPart;
import jogo.voxel.WoodType;
import jogo.voxel.blocks.CraftingTableBlockType;
import jogo.voxel.blocks.FurnaceBlockType;

/** Regras dos cliques no inventário, fora do HudAppState (issue #116). */
class InventoryCursorTest {

    private static final boolean LEFT = true;
    private static final boolean RIGHT = false;

    private InventoryCursor cursor;
    private Container chest;

    @BeforeEach
    void setUp() {
        cursor = new InventoryCursor();
        chest = new Container(ContainerKind.CHEST, "Baú", 27);
    }

    private static Item stone(int qty) {
        return new FamilyItem<>(StoneType.STONE, StonePart.RAW, qty);
    }

    private static Item log(int qty) {
        return new FamilyItem<>(WoodType.OAK, WoodPart.LOG, qty);
    }

    private static Container inventory() {
        return new Container(ContainerKind.INVENTORY, "Inventário", PlayerInventoryLayout.PERSONAL_INV_TOTAL_SIZE);
    }

    @Test
    void esquerdoPegaNaPilhaInteiraEPousaEmSlotVazio() {
        Item pile = stone(10);
        chest.setItem(0, pile);
        cursor.click(chest, chest, 0, LEFT);
        assertSame(pile, cursor.getCursorItem());
        assertNull(chest.getItem(0));

        cursor.click(chest, chest, 5, LEFT);
        assertTrue(cursor.isEmpty());
        assertSame(pile, chest.getItem(5));
    }

    @Test
    void esquerdoJuntaAteAoMaximoEORestoFicaNaMao() {
        chest.setItem(0, stone(60));
        chest.setItem(1, stone(10));
        cursor.click(chest, chest, 1, LEFT);
        cursor.click(chest, chest, 0, LEFT);
        assertEquals(64, chest.getItem(0).getQuantity());
        assertEquals(6, cursor.getCursorItem().getQuantity());
    }

    @Test
    void esquerdoTrocaItensDiferentes() {
        Item s = stone(3);
        Item l = log(2);
        chest.setItem(0, s);
        chest.setItem(1, l);
        cursor.click(chest, chest, 0, LEFT);
        cursor.click(chest, chest, 1, LEFT);
        assertSame(s, chest.getItem(1));
        assertSame(l, cursor.getCursorItem());
    }

    @Test
    void direitoTiraMetadeArredondadaParaCima() {
        chest.setItem(0, stone(5));
        cursor.click(chest, chest, 0, RIGHT);
        assertEquals(3, cursor.getCursorItem().getQuantity());
        assertEquals(2, chest.getItem(0).getQuantity());
    }

    @Test
    void direitoPousaUmaUnidade() {
        chest.setItem(1, stone(2));
        chest.setItem(0, stone(4));
        cursor.click(chest, chest, 0, LEFT); // 4 na mão
        cursor.click(chest, chest, 2, RIGHT); // vazio
        cursor.click(chest, chest, 1, RIGHT); // pilha igual
        assertEquals(1, chest.getItem(2).getQuantity());
        assertEquals(3, chest.getItem(1).getQuantity());
        assertEquals(2, cursor.getCursorItem().getQuantity());
    }

    @Test
    void slotDeArmaduraSoAceitaAPecaCerta() {
        Container inv = inventory();
        inv.setItem(0, stone(1));
        cursor.click(inv, inv, 0, LEFT);
        cursor.click(inv, inv, PlayerInventoryLayout.HELMET_SLOT, LEFT);
        assertNull(inv.getItem(PlayerInventoryLayout.HELMET_SLOT));
        assertFalse(cursor.isEmpty());

        Container inv2 = inventory();
        InventoryCursor c2 = new InventoryCursor();
        inv2.setItem(0, new ArmorItem(ArmorMaterial.IRON, ArmorType.BOOTS));
        c2.click(inv2, inv2, 0, LEFT);
        c2.click(inv2, inv2, PlayerInventoryLayout.HELMET_SLOT, LEFT);
        assertNull(inv2.getItem(PlayerInventoryLayout.HELMET_SLOT)); // botas não vão para o capacete
        c2.click(inv2, inv2, PlayerInventoryLayout.BOOTS_SLOT, LEFT);
        assertTrue(c2.isEmpty());
        assertTrue(inv2.getItem(PlayerInventoryLayout.BOOTS_SLOT) instanceof ArmorItem);
    }

    @Test
    void combustivelDaFornalhaSoAceitaCombustiveis() {
        FurnaceContainer furnace = new FurnaceContainer();
        Container inv = inventory();
        inv.setItem(0, stone(1));
        cursor.click(furnace, inv, 0, LEFT);
        cursor.click(furnace, furnace, FurnaceBlockType.FUEL_SLOT, LEFT);
        assertNull(furnace.getItem(FurnaceBlockType.FUEL_SLOT));

        inv.setItem(1, new SimpleItem(SimpleItemType.COAL, 2));
        cursor.click(furnace, inv, 1, LEFT); // troca a pedra pelo carvão
        cursor.click(furnace, furnace, FurnaceBlockType.FUEL_SLOT, LEFT);
        assertEquals(2, furnace.getItem(FurnaceBlockType.FUEL_SLOT).getQuantity());
    }

    @Test
    void resultadoDaFornalhaVaiParaAMaoEJuntaAteAoLimite() {
        FurnaceContainer furnace = new FurnaceContainer();
        furnace.setItem(FurnaceBlockType.RESULT_SLOT, stone(10));
        cursor.click(furnace, furnace, FurnaceBlockType.RESULT_SLOT, LEFT);
        assertEquals(10, cursor.getCursorItem().getQuantity());
        assertNull(furnace.getItem(FurnaceBlockType.RESULT_SLOT));

        cursor.getCursorItem().setQuantity(60);
        furnace.setItem(FurnaceBlockType.RESULT_SLOT, stone(10));
        cursor.click(furnace, furnace, FurnaceBlockType.RESULT_SLOT, LEFT);
        assertEquals(64, cursor.getCursorItem().getQuantity());
        assertEquals(6, furnace.getItem(FurnaceBlockType.RESULT_SLOT).getQuantity());
    }

    @Test
    void resultadoDoCrafting2x2GastaOTroncoERecalcula() {
        Container inv = inventory();
        inv.setItem(0, log(2));
        cursor.click(inv, inv, 0, LEFT);
        cursor.click(inv, inv, PlayerInventoryLayout.CRAFT_GRID_START, LEFT);
        Item result = inv.getItem(PlayerInventoryLayout.CRAFT_RESULT_SLOT);
        assertEquals(4, result.getQuantity()); // tábuas calculadas ao pousar o tronco

        cursor.click(inv, inv, PlayerInventoryLayout.CRAFT_RESULT_SLOT, LEFT);
        assertEquals(4, cursor.getCursorItem().getQuantity());
        assertEquals(1, inv.getItem(PlayerInventoryLayout.CRAFT_GRID_START).getQuantity());
        assertEquals(4, inv.getItem(PlayerInventoryLayout.CRAFT_RESULT_SLOT).getQuantity()); // sobra um tronco

        cursor.click(inv, inv, PlayerInventoryLayout.CRAFT_RESULT_SLOT, LEFT); // junta à mão
        assertEquals(8, cursor.getCursorItem().getQuantity());
        assertNull(inv.getItem(PlayerInventoryLayout.CRAFT_RESULT_SLOT));
    }

    @Test
    void putBackVaiParaOContentorMasNuncaParaOResultado() {
        Container table = new Container(ContainerKind.CRAFTING_TABLE, "Mesa", CraftingTableBlockType.RESULT_SLOT + 1);
        for (int i = 0; i < CraftingTableBlockType.RESULT_SLOT; i++) table.setItem(i, log(1));
        Container inv = inventory();
        inv.setItem(0, stone(3));
        cursor.click(table, inv, 0, LEFT);

        assertFalse(cursor.putBack(item -> false, table)); // grelha cheia: o resultado não conta
        assertFalse(cursor.isEmpty());

        table.setItem(4, null);
        assertTrue(cursor.putBack(item -> false, table));
        assertEquals(3, table.getItem(4).getQuantity());
        assertTrue(cursor.isEmpty());
    }

    @Test
    void putBackUsaPrimeiroOInventario() {
        chest.setItem(0, stone(3));
        cursor.click(chest, chest, 0, LEFT);
        assertTrue(cursor.putBack(item -> true, chest));
        assertTrue(cursor.isEmpty());
        assertNull(chest.getItem(0));
    }
}
