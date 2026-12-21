package jogo.voxel.terrainGenerator;

import jogo.voxel.VoxelPalette;

public class TerrainGenerator {

    private final PerlinNoise perlin;
    private final BiomeGenerator biomes;

    // Parâmetros do terreno (a altura média e a amplitude vêm de cada Biome)
    private static final double SCALE = 0.008;// Controlando a frequência do relevo, menor valor = colinas mais largas e suaves

    // Parâmetros do Perlin Noise
    private static final int OCTAVES = 4; // Número de camadas de detalhe somadas
    private static final double PERSISTENCE = 0.5; // Peso de cada oitava seguinte na altura
    private static final double LACUNARITY = 2.0; // Frequência de cada oitava seguinte em relação à anterior

    // Parâmetros adicionais
    public static final int SEA_LEVEL = 64;
    private static final int PEAK_HEIGHT = 105; // Altura a partir da qual o terreno é desenhado por pedras


    // Construtor que recebe uma seed
    public TerrainGenerator(long seed) {
        this.perlin = new PerlinNoise(seed);
        this.biomes = new BiomeGenerator(seed);
    }

    //Devolve a altura do bloco sólido mais alto no ponto (x,z)
    public int generateTerrainHeight(int x, int z) {
        double noiseValue = perlin.fractalBrownianMotion(x * SCALE, z * SCALE, OCTAVES, PERSISTENCE, LACUNARITY); //Calcula o valor do ruído Perlin para a posição (x,z), o valor está entre -1 e 1

        // Mistura a altura de cada bioma pelo seu peso neste ponto, para não haver degraus nas fronteiras
        double[] weights = biomes.getWeights(x, z);
        Biome[] all = BiomeGenerator.biomes();
        double height = 0.0;
        for (int i = 0; i < all.length; i++) {
            height += weights[i] * (all[i].medianHeight + noiseValue * all[i].amplitude);
        }
        return Math.max(1, (int) Math.round(height)); // Garante que a altura mínima seja 1
    }

    // Bioma dominante na coluna (x,z)
    public Biome getBiome(int x, int z) {
        return biomes.getBiome(x, z);
    }

    // Devolve a altura do bloco mais alto (terreno ou água) nesta coluna.
    public int getHighestBlockY(int surfaceHeight) {
        return Math.max(surfaceHeight, SEA_LEVEL); // se a superfície estiver abaixo do nível do mar, devolve o nível do mar
    }

    // Coloca o bloco correto na posição (x,y,z) do mundo, devolvendo o ID do bloco
    public byte chooseBlockId(int y, int surfaceHeight, Biome biome) {
       
        // Acima do terreno: água até ao nível do mar, ar daí para cima
        if (y > surfaceHeight) {
            return y <= SEA_LEVEL ? VoxelPalette.WATER_ID : VoxelPalette.AIR_ID;
        }

        boolean peak = surfaceHeight >= PEAK_HEIGHT;  // Determina se o ponto é considerado um pico de montanha
        int depth = surfaceHeight - y; // Calcula a profundidade do bloco em relação à superfície
        boolean bellowBeachLine = surfaceHeight <= SEA_LEVEL+2; // Determina se o ponto está abaixo do nível do mar

        if (depth == 0) {
            if (peak) return biome == Biome.SNOW ? VoxelPalette.CALCITE_ID : VoxelPalette.STONE_ID; // Pico: nevado ou de pedra
            if (bellowBeachLine){
                if (surfaceHeight >= SEA_LEVEL - 2) return VoxelPalette.SAND_ID;
                return VoxelPalette.GRAVEL_ID;
            }
            return biome.surfaceBlock; // Bloco de superfície do bioma
        }else if (depth <= 4) {
            if (peak) return VoxelPalette.STONE_ID;
            if (bellowBeachLine){
                if (surfaceHeight >= SEA_LEVEL - 2) return VoxelPalette.SAND_ID;
                return VoxelPalette.GRAVEL_ID;
            }
            return biome.subsurfaceBlock; // Blocos logo abaixo da superfície, conforme o bioma
        }
        if (generateOre(y, 5, 50, 110, 0.08)) {
            return VoxelPalette.COAL_ORE_ID;
        }

        return VoxelPalette.STONE_ID;
    }

    private boolean generateOre(int y, int minY, int peakY, int maxY, double maxChance) {
    if (y <= minY || y >= maxY) {
        return false;
    }

    double factor = (y <= peakY)
        ? (double) (y - minY) / (peakY - minY)
        : (double) (maxY - y) / (maxY - peakY);

    return Math.random() < maxChance * factor;
}
}