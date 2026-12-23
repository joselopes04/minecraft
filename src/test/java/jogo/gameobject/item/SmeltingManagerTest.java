package jogo.gameobject.item;

import static jogo.config.WorldConfig.Crafting.SMELT_TIME_SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jogo.voxel.OrePart;
import jogo.voxel.OreType;
import jogo.voxel.WoodPart;
import jogo.voxel.WoodType;

/** Combustíveis da fornalha: detetados pelo tipo do item, com os mesmos tempos de antes. */
class SmeltingManagerTest {

    private static final float EPS = 1e-4f;

    @Test
    void aceitaOsCombustiveisPeloTipo() {
        assertTrue(SmeltingManager.isFuel(new SimpleItem(SimpleItemType.STICK, 1)));
        assertTrue(SmeltingManager.isFuel(new SimpleItem(SimpleItemType.COAL, 1)));
        assertTrue(SmeltingManager.isFuel(new SimpleItem(SimpleItemType.CHARCOAL, 1)));
        assertTrue(SmeltingManager.isFuel(new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS)));
        assertTrue(SmeltingManager.isFuel(new FamilyItem<>(WoodType.BIRCH, WoodPart.LOG)));
        assertTrue(SmeltingManager.isFuel(new FamilyItem<>(OreType.COAL, OrePart.BLOCK)));
        assertTrue(SmeltingManager.isFuel(new BucketItem(BucketItem.Content.LAVA_ID)));
    }

    @Test
    void recusaOQueNaoArde() {
        assertFalse(SmeltingManager.isFuel(new SimpleItem(SimpleItemType.DIAMOND, 1)));
        assertFalse(SmeltingManager.isFuel(new FamilyItem<>(OreType.IRON, OrePart.BLOCK))); // só o bloco de carvão
        assertFalse(SmeltingManager.isFuel(new BucketItem(BucketItem.Content.WATER_ID)));
        assertFalse(SmeltingManager.isFuel(null));
    }

    @Test
    void temposDeQueimaNaoMudaram() {
        assertEquals(SMELT_TIME_SECONDS * 0.5f, SmeltingManager.getFuelDuration(new SimpleItem(SimpleItemType.STICK, 1)), EPS);
        assertEquals(SMELT_TIME_SECONDS * 1.5f,
                SmeltingManager.getFuelDuration(new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS)), EPS);
        assertEquals(SMELT_TIME_SECONDS * 1.5f,
                SmeltingManager.getFuelDuration(new FamilyItem<>(WoodType.OAK, WoodPart.LOG)), EPS);
        assertEquals(SMELT_TIME_SECONDS * 8f, SmeltingManager.getFuelDuration(new SimpleItem(SimpleItemType.COAL, 1)), EPS);
        assertEquals(SMELT_TIME_SECONDS * 8f, SmeltingManager.getFuelDuration(new SimpleItem(SimpleItemType.CHARCOAL, 1)), EPS);
        assertEquals(SMELT_TIME_SECONDS * 32f,
                SmeltingManager.getFuelDuration(new FamilyItem<>(OreType.COAL, OrePart.BLOCK)), EPS);
        assertEquals(SMELT_TIME_SECONDS * 20f,
                SmeltingManager.getFuelDuration(new BucketItem(BucketItem.Content.LAVA_ID)), EPS);
    }
}
