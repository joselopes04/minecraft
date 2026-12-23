package jogo.gameobject.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
        for (int i = 0; i < 4; i++) {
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
    void craftGastaOTronco() {
        Container inv = inventory();
        inv.setItem(PlayerInventoryLayout.CRAFT_GRID_START + 3, new FamilyItem<>(WoodType.OAK, WoodPart.LOG));
        CraftingManager.craftFromInventory(inv);
        assertNull(inv.getItem(PlayerInventoryLayout.CRAFT_GRID_START + 3));
    }
}
