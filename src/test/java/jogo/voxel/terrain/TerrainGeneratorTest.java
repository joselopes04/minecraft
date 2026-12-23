package jogo.voxel.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A mesma seed gera o mesmo terreno (issue #83).
 * Os minérios ficam de fora: generateOre usa Math.random(), por isso só se comparam
 * os blocos até 4 abaixo da superfície (superfície, subsolo, água e ar), onde não há minério.
 */
class TerrainGeneratorTest {

    private static final long SEED = 1234L;
    private static final int RANGE = 64;
    private static final int STEP = 7;

    @Test
    void mesmaSeedDaAsMesmasAlturasBiomasELagos() {
        TerrainGenerator a = new TerrainGenerator(SEED);
        TerrainGenerator b = new TerrainGenerator(SEED);
        for (int x = -RANGE; x <= RANGE; x += STEP) {
            for (int z = -RANGE; z <= RANGE; z += STEP) {
                assertEquals(a.generateTerrainHeight(x, z), b.generateTerrainHeight(x, z), "altura em " + x + "," + z);
                assertEquals(a.getBiome(x, z), b.getBiome(x, z), "bioma em " + x + "," + z);
                assertEquals(a.getLavaLake(x, z), b.getLavaLake(x, z), "lago de lava em " + x + "," + z);
            }
        }
    }

    @Test
    void mesmaSeedDaOsMesmosBlocosPertoDaSuperficie() {
        TerrainGenerator a = new TerrainGenerator(SEED);
        TerrainGenerator b = new TerrainGenerator(SEED);
        for (int x = -RANGE; x <= RANGE; x += STEP) {
            for (int z = -RANGE; z <= RANGE; z += STEP) {
                int surface = a.generateTerrainHeight(x, z);
                Biome biome = a.getBiome(x, z);
                for (int y = surface - 4; y <= surface + 10; y++) {
                    assertEquals(a.chooseBlockId(x, y, z, surface, biome), b.chooseBlockId(x, y, z, surface, biome),
                            "bloco em " + x + "," + y + "," + z);
                }
            }
        }
    }

    @Test
    void seedDiferenteMudaOTerreno() {
        TerrainGenerator a = new TerrainGenerator(SEED);
        TerrainGenerator b = new TerrainGenerator(SEED + 1);
        boolean differs = false;
        for (int x = -RANGE; x <= RANGE && !differs; x += STEP) {
            for (int z = -RANGE; z <= RANGE && !differs; z += STEP) {
                differs = a.generateTerrainHeight(x, z) != b.generateTerrainHeight(x, z);
            }
        }
        assertTrue(differs);
    }
}
