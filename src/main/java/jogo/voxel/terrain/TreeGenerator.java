package jogo.voxel.terrain;

import java.util.Random;

import static jogo.config.TerrainConfig.Trees.*;
import static jogo.config.TerrainConfig.Relief.SEA_LEVEL;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

/**
 * Gera as árvores (e os cactos do deserto) de cada bioma.
 *
 * O mundo é dividido em células de TREE_CELL x TREE_CELL blocos; cada célula tem no máximo uma árvore,
 * com posição e forma tiradas de um Random que só depende da seed e da célula. Assim, cada
 * coluna de chunks consegue desenhar a sua parte de uma árvore que está na coluna vizinha,
 * sem precisar que esta já exista: desenha-se a árvore inteira e o BlockSink ignora os
 * blocos que caem fora da coluna.
 */
public class TreeGenerator {

    /** Recebe os blocos de uma árvore. overwriteLeaves = true para troncos (podem tapar folhas). */
    @FunctionalInterface
    public interface BlockSink {
        /**
         * Recebe um bloco da árvore.
         *
         * @param worldX coordenada x do mundo
         * @param y altura
         * @param worldZ coordenada z do mundo
         * @param id id do bloco (tronco ou folhas)
         * @param overwriteLeaves true se o bloco pode substituir folhas já colocadas
         */
        void set(int worldX, int y, int worldZ, byte id, boolean overwriteLeaves);
    }

    /** Como tratar os cantos de uma camada de folhas. */
    private enum LeafCorners {
        /** Mantém os quatro cantos. */
        KEEP,
        /** Cada canto fica ou não, ao acaso (com o Random da árvore). */
        RANDOM,
        /** Tira os quatro cantos. */
        CUT
    }

    private final TerrainGenerator terrain;
    private final long seed;

    /**
     * Cria o gerador de árvores.
     *
     * @param terrain gerador do terreno (dá a altura do chão e o bioma de cada árvore)
     * @param seed seed do mundo
     */
    public TreeGenerator(TerrainGenerator terrain, long seed) {
        this.terrain = terrain;
        this.seed = seed;
    }

    /**
     * Desenha todas as árvores que podem ter blocos na coluna com canto (baseX, baseZ).
     *
     * @param baseX x do canto da coluna
     * @param baseZ z do canto da coluna
     * @param size lado da coluna, em blocos
     * @param sink recebe cada bloco das árvores (e ignora os que caem fora da coluna)
     */
    public void generateTrees(int baseX, int baseZ, int size, BlockSink sink) {
        int minCellX = Math.floorDiv(baseX - MAX_TREE_RADIUS, TREE_CELL);
        int maxCellX = Math.floorDiv(baseX + size - 1 + MAX_TREE_RADIUS, TREE_CELL);
        int minCellZ = Math.floorDiv(baseZ - MAX_TREE_RADIUS, TREE_CELL);
        int maxCellZ = Math.floorDiv(baseZ + size - 1 + MAX_TREE_RADIUS, TREE_CELL);
        for (int cx = minCellX; cx <= maxCellX; cx++) {
            for (int cz = minCellZ; cz <= maxCellZ; cz++) {
                generateCell(cx, cz, sink);
            }
        }
    }

    // A árvore (se houver) de uma célula. Tem de fazer sempre os mesmos sorteios pela mesma ordem.
    private void generateCell(int cellX, int cellZ, BlockSink sink) {
        Random rnd = new Random(seed ^ (cellX * 341873128712L) ^ (cellZ * 132897987541L) ^ 0x54524545L);
        int x = cellX * TREE_CELL + rnd.nextInt(TREE_CELL);
        int z = cellZ * TREE_CELL + rnd.nextInt(TREE_CELL);
        double chance = rnd.nextDouble();

        Biome biome = terrain.getBiome(x, z);
        if (chance >= biome.treeDensity) return; // Esta célula não tem árvore

        int h = terrain.generateTerrainHeight(x, z);
        if (h < SEA_LEVEL) return;                         // Debaixo de água
        if (terrain.chooseBlockId(x, h, z, h, biome) != biome.surfaceBlock) return; // Praia, pico de pedra/neve...
        if (terrain.getLavaLake(x, z) != null) return;                        // Dentro de um lago de lava

        if (biome.tree == null) {
            if (h <= SEA_LEVEL + 2) return; // Nada de cactos na praia
            cactus(sink, x, h, z, rnd);
            return;
        }

        WoodType wood = biome.tree;
        if (biome == Biome.FOREST && rnd.nextDouble() < FOREST_OAK_CHANCE) wood = WoodType.OAK;

        switch (wood) {
            case OAK      -> oak(sink, x, h, z, rnd, wood, 4);
            case BIRCH    -> oak(sink, x, h, z, rnd, wood, 5);
            case SPRUCE   -> spruce(sink, x, h, z, rnd);
            case JUNGLE   -> jungle(sink, x, h, z, rnd);
            case ACACIA   -> acacia(sink, x, h, z, rnd);
            case DARK_OAK -> {
                // Tronco 2x2: as 4 colunas têm de estar à mesma altura
                if (terrain.generateTerrainHeight(x + 1, z) != h
                        || terrain.generateTerrainHeight(x, z + 1) != h
                        || terrain.generateTerrainHeight(x + 1, z + 1) != h) return;
                darkOak(sink, x, h, z, rnd);
            }
        }
    }

    // ---------- Formas ----------

    // Carvalho e bétula: tronco reto, copa de 2 camadas largas e 2 estreitas
    private void oak(BlockSink sink, int x, int h, int z, Random rnd, WoodType wood, int minTrunk) {
        int top = h + minTrunk + rnd.nextInt(3);
        byte leaves = VoxelPalette.leavesId(wood);
        trunk(sink, x, z, h + 1, top, VoxelPalette.logId(wood));
        layer(sink, x, z, 2, top - 2, leaves, LeafCorners.RANDOM, rnd);
        layer(sink, x, z, 2, top - 1, leaves, LeafCorners.RANDOM, rnd);
        layer(sink, x, z, 1, top, leaves, LeafCorners.RANDOM, rnd);
        layer(sink, x, z, 1, top + 1, leaves, LeafCorners.CUT, rnd);
    }

    // Abeto: tronco alto e cone de folhas com raio a alternar entre 1 e 2
    private void spruce(BlockSink sink, int x, int h, int z, Random rnd) {
        int top = h + 6 + rnd.nextInt(4);
        byte leaves = VoxelPalette.SPRUCE_LEAVES_ID;
        trunk(sink, x, z, h + 1, top, VoxelPalette.SPRUCE_LOG_ID);
        sink.set(x, top + 1, z, leaves, false);
        layer(sink, x, z, 1, top, leaves, LeafCorners.CUT, rnd);
        for (int y = top - 1; y >= h + 3; y--) {
            int r = ((top - y) % 2 == 1) ? 2 : 1;
            if (r == 2 && y < h + 5 && top - h > 7) r = 3; // A base das árvores maiores é mais larga
            layer(sink, x, z, r, y, leaves, LeafCorners.CUT, rnd);
        }
    }

    // Selva: tronco muito alto e copa larga no topo
    private void jungle(BlockSink sink, int x, int h, int z, Random rnd) {
        int top = h + 9 + rnd.nextInt(5);
        byte leaves = VoxelPalette.JUNGLE_LEAVES_ID;
        trunk(sink, x, z, h + 1, top, VoxelPalette.JUNGLE_LOG_ID);
        layer(sink, x, z, 3, top - 1, leaves, LeafCorners.CUT, rnd);
        layer(sink, x, z, 3, top, leaves, LeafCorners.RANDOM, rnd);
        layer(sink, x, z, 2, top + 1, leaves, LeafCorners.RANDOM, rnd);
        layer(sink, x, z, 1, top + 2, leaves, LeafCorners.CUT, rnd);
    }

    // Acácia: tronco que se inclina na diagonal e copa achatada
    private void acacia(BlockSink sink, int x, int h, int z, Random rnd) {
        byte log = VoxelPalette.ACACIA_LOG_ID;
        byte leaves = VoxelPalette.ACACIA_LEAVES_ID;
        int straight = h + 4 + rnd.nextInt(2);
        trunk(sink, x, z, h + 1, straight, log);

        int dx = rnd.nextBoolean() ? 1 : -1;
        int dz = rnd.nextBoolean() ? 1 : -1;
        int bend = 1 + rnd.nextInt(2);
        int y = straight;
        for (int i = 0; i < bend; i++) {
            x += dx; z += dz; y++;
            sink.set(x, y, z, log, true);
        }
        layer(sink, x, z, 3, y + 1, leaves, LeafCorners.CUT, rnd);
        layer(sink, x, z, 1, y + 2, leaves, LeafCorners.KEEP, rnd);
    }

    // Carvalho escuro: tronco 2x2 e copa larga e baixa
    private void darkOak(BlockSink sink, int x, int h, int z, Random rnd) {
        int top = h + 5 + rnd.nextInt(3);
        byte log = VoxelPalette.DARK_OAK_LOG_ID;
        byte leaves = VoxelPalette.DARK_OAK_LEAVES_ID;
        for (int ox = 0; ox <= 1; ox++)
            for (int oz = 0; oz <= 1; oz++)
                trunk(sink, x + ox, z + oz, h + 1, top, log);
        rect(sink, x - 2, x + 3, z - 2, z + 3, top - 1, leaves, LeafCorners.CUT, rnd);
        rect(sink, x - 2, x + 3, z - 2, z + 3, top, leaves, LeafCorners.RANDOM, rnd);
        rect(sink, x - 1, x + 2, z - 1, z + 2, top + 1, leaves, LeafCorners.CUT, rnd);
    }

    // Cacto: coluna de 1 a 3 blocos
    private void cactus(BlockSink sink, int x, int h, int z, Random rnd) {
        int height = 1 + rnd.nextInt(3);
        for (int y = h + 1; y <= h + height; y++) sink.set(x, y, z, VoxelPalette.CACTUS_ID, false);
    }

    // ---------- Ajudas ----------

    private void trunk(BlockSink sink, int x, int z, int fromY, int toY, byte log) {
        for (int y = fromY; y <= toY; y++) sink.set(x, y, z, log, true);
    }

    // Camada quadrada de folhas com raio r à volta de (x, z)
    private void layer(BlockSink sink, int x, int z, int r, int y, byte leaves, LeafCorners corners, Random rnd) {
        rect(sink, x - r, x + r, z - r, z + r, y, leaves, corners, rnd);
    }

    private void rect(BlockSink sink, int x0, int x1, int z0, int z1, int y, byte leaves, LeafCorners corners, Random rnd) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                if (corner && (corners == LeafCorners.CUT || (corners == LeafCorners.RANDOM && rnd.nextBoolean()))) continue;
                sink.set(x, y, z, leaves, false);
            }
        }
    }
}
