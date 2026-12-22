package jogo.voxel;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jogo.gameobject.item.FamilyItem;

/** Testes de contrato das validações de FamilyItem, VoxelPalette (idInRange e faixas de ids) e OrePart. */
class PaletteValidationTest {

    @Test
    void familyItemRecusaVarianteQueNaoExiste() {
        assertThrows(IllegalArgumentException.class,
                () -> new FamilyItem<>(StoneType.GRANITE, StonePart.BRICKS)); // granito não tem tijolos
    }

    @Test
    void familyItemRecusaNull() {
        assertThrows(NullPointerException.class, () -> new FamilyItem<StonePart>(null, StonePart.RAW));
    }

    @Test
    void familyItemAceitaVarianteValida() {
        assertDoesNotThrow(() -> new FamilyItem<>(StoneType.STONE, StonePart.BRICKS));
    }

    @Test
    void relvasAtuaisFicamNaFaixa() {
        for (GrassType g : GrassType.values()) {
            int id = VoxelPalette.grassId(g);
            assertTrue(id == VoxelPalette.GRASS_ID
                    || (id >= VoxelPalette.GRASS_START && id <= VoxelPalette.GRASS_END), g + " -> " + id);
        }
    }

    @Test
    void minereosAtuaisFicamNaFaixa() {
        for (OreType o : OreType.values()) {
            for (OrePart p : OrePart.values()) {
                int id = VoxelPalette.oreId(o, p);
                assertTrue(id >= VoxelPalette.ORE_START && id <= VoxelPalette.ORE_END, o + "/" + p + " -> " + id);
            }
        }
    }

    @Test
    void idInRangeAceitaOsLimites() {
        assertEquals(10, VoxelPalette.idInRange(10, 19, 0, "x"));
        assertEquals(19, VoxelPalette.idInRange(10, 19, 9, "x"));
    }

    @Test
    void idInRangeRecusaForaDaFaixa() {
        assertThrows(IllegalStateException.class, () -> VoxelPalette.idInRange(10, 19, 10, "x")); // invadiria o 20
        assertThrows(IllegalStateException.class, () -> VoxelPalette.idInRange(10, 19, -1, "x"));
    }

    @Test
    void pedrasEMadeirasAtuaisFicamNaFaixa() {
        for (StoneType s : StoneType.values())
            for (StonePart p : StonePart.values())
                assertDoesNotThrow(() -> VoxelPalette.stoneId(s, p), s + "/" + p);
        for (WoodType w : WoodType.values())
            for (WoodPart p : WoodPart.values())
                assertDoesNotThrow(() -> VoxelPalette.woodId(w, p), w + "/" + p);
    }

    @Test
    void soOMinerioPorFundirERaw() {
        assertTrue(OrePart.ORE.isRawOre());
        assertTrue(OrePart.DEEPSLATE_ORE.isRawOre());
        assertFalse(OrePart.BLOCK.isRawOre());
    }
}
