package jogo.gameobject.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jogo.inventory.Container;
import jogo.inventory.ContainerKind;
import jogo.inventory.PlayerInventoryLayout;
import jogo.voxel.WoodPart;
import jogo.voxel.WoodType;

/** Grelha 2x2 do inventário: lida a partir de PlayerInventoryLayout.CRAFT_GRID_START. */
class CraftingManagerTest {

    private static Container inventory() {
        return new Container(ContainerKind.INVENTORY, "Inventário", PlayerInventoryLayout.PERSONAL_INV_TOTAL_SIZE);
    }

    @Test
    void troncoEmQualquerSlotDaGrelhaDaTabuas() {
        for (int i = 0; i < PlayerInventoryLayout.CRAFT_GRID_SIZE; i++) {
            Container inv = inventory();
            inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START + i, new FamilyItem<>(WoodType.OAK, WoodPart.LOG));
            Item result = CraftingManager.findInventoryMatch(inv);
            assertEquals(new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS).getName(), result.getName());
            assertEquals(4, result.getQuantity());
        }
    }

    @Test
    void foraDaGrelhaNaoConta() {
        Container inv = inventory();
        inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START - 1, new FamilyItem<>(WoodType.OAK, WoodPart.LOG)); // inventário normal
        assertNull(CraftingManager.findInventoryMatch(inv));
    }

    @Test
    void quatroTabuasNaGrelhaDaoMesaDeCrafting() {
        // Os 4 slots da grelha têm de cair num quadrado 2x2 da 3x3 (posições 0, 1, 3, 4)
        Container inv = inventory();
        for (int i = 0; i < PlayerInventoryLayout.CRAFT_GRID_SIZE; i++) {
            inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START + i, new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS));
        }
        Item result = CraftingManager.findInventoryMatch(inv);
        assertTrue(SimpleItemType.isAnyOf(result, SimpleItemType.CRAFTING_TABLE));
    }

    @Test
    void duasTabuasNaVerticalDaoPausEmQualquerColuna() {
        // Slots 0 e 2 da grelha 2x2 são a coluna da esquerda; 1 e 3 a da direita
        for (int col = 0; col < 2; col++) {
            Container inv = inventory();
            inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START + col, new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS));
            inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START + col + 2, new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS));
            Item result = CraftingManager.findInventoryMatch(inv);
            assertTrue(SimpleItemType.isAnyOf(result, SimpleItemType.STICK), "coluna " + col);
        }
    }

    @Test
    void duasTabuasNaHorizontalNaoDaoPaus() {
        // Linha de cima da grelha 2x2 (slots 0 e 1): os paus pedem as tábuas na vertical
        Container inv = inventory();
        inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START, new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS));
        inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START + 1, new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS));
        assertFalse(SimpleItemType.isAnyOf(CraftingManager.findInventoryMatch(inv), SimpleItemType.STICK));
    }

    @Test
    void craftGastaOTronco() {
        Container inv = inventory();
        inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START + 3, new FamilyItem<>(WoodType.OAK, WoodPart.LOG));
        CraftingManager.craftFromInventory(inv);
        assertNull(inv.getItem(PlayerInventoryLayout.CRAFT_GRID_START + 3));
    }

    @Test
    void receitaSemNovePosicoesLancaInvalidRecipeException() {
        String[] oito = new String[8];
        assertThrows(InvalidRecipeException.class, () -> new CraftingRecipe(oito, () -> null, 1));
    }

    @Test
    void receitaSemResultadoOuComQuantidadeZeroLancaInvalidRecipeException() {
        String[] nove = {"stone", null, null, null, null, null, null, null, null};
        assertThrows(InvalidRecipeException.class, () -> new CraftingRecipe(nove, null, 1));
        assertThrows(InvalidRecipeException.class, () -> new CraftingRecipe(nove, () -> null, 0));
    }
}
