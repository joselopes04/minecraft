package jogo.voxel;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jogo.gameobject.item.FamilyItem;

/** Testes de contrato das validações de FamilyItem, VoxelPalette.grassId/oreId e OrePart. */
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
    void soOMinerioPorFundirERaw() {
        assertTrue(OrePart.ORE.isRawOre());
        assertTrue(OrePart.DEEPSLATE_ORE.isRawOre());
        assertFalse(OrePart.BLOCK.isRawOre());
    }
}
