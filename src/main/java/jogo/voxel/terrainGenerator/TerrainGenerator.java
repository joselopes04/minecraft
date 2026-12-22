package jogo.voxel.terrainGenerator;

import jogo.voxel.OrePart;
import jogo.voxel.OreType;
import jogo.voxel.StoneType;
import jogo.voxel.VoxelPalette;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TerrainGenerator {

    private final PerlinNoise perlin;
    private final PerlinNoise continentNoise; // Decide onde há terra e onde há oceano
    private final BiomeGenerator biomes;
    private final TreeGenerator trees;

    // Parâmetros dos oceanos
    private static final double CONTINENT_SCALE = 0.0007; // Frequência muito baixa = oceanos e continentes com milhares de blocos
    private static final double OCEAN_THRESHOLD = -0.05;  // Abaixo deste valor de ruído é oceano (maior = mais oceano)
    private static final double COAST_WIDTH = 0.12;  // Largura da transição terra/mar (maior = costas mais suaves)
    private static final int OCEAN_FLOOR = 44;// Altura média do fundo do oceano
    private static final int OCEAN_FLOOR_AMPLITUDE = 8;   // Variação do fundo do oceano

    // Parâmetros do terreno (a altura média e a amplitude vêm de cada Biome)
    private static final double SCALE = 0.008;// Controlando a frequência do relevo, menor valor = colinas mais largas e suaves

    // Parâmetros do Perlin Noise
    private static final int OCTAVES = 4; // Número de camadas de detalhe somadas
    private static final double PERSISTENCE = 0.5; // Peso de cada oitava seguinte na altura
    private static final double LACUNARITY = 2.0; // Frequência de cada oitava seguinte em relação à anterior

    // Parâmetros adicionais
    public static final int SEA_LEVEL = 64;
    private static final int PEAK_HEIGHT = 105; // Altura a partir da qual o terreno é desenhado por pedras
    private static final int DEEPSLATE_LEVEL = 20; // Abaixo desta altura a pedra (e os minérios) passam a deepslate

    // Parâmetros dos lagos de lava
    private static final int LAVA_CELL = 64;              // O mundo é dividido em células de 64x64; cada uma tem no máximo 1 lago
    private static final double LAVA_LAKE_CHANCE = 0.5;   // Probabilidade de uma célula ter lago 1 em 2
    private static final int LAVA_MIN_RADIUS = 4;
    private static final int LAVA_MAX_RADIUS = 8;
    private static final int LAVA_MIN_DEPTH = 2;
    private static final int LAVA_MAX_DEPTH = 4;
    private static final int LAVA_MARGIN = LAVA_MAX_RADIUS + 3; // Mantém o lago (com a borda irregular) dentro da sua célula

    // Coluna de um lago de lava: lava em (bottom, level], ar em (level, superfície]
    public record LavaLake(int level, int bottom) { }

    // Mancha de uma pedra no subsolo: aparece onde o ruído 3D passa o threshold, entre minY e maxY
    // (scale menor = manchas maiores; threshold maior = manchas mais raras)
    private record StoneVein(StoneType type, PerlinNoise noise, double scale, double threshold, int minY, int maxY) { }

    private final List<StoneVein> veins = new ArrayList<>();

    private final long seed;

    // Construtor que recebe uma seed
    public TerrainGenerator(long seed) {
        this.seed = seed;
        this.perlin = new PerlinNoise(seed*67);
        this.continentNoise = new PerlinNoise(seed *76);
        this.biomes = new BiomeGenerator(seed*6);
        this.trees = new TreeGenerator(this, seed);

        addVein(StoneType.GRANITE,  0.06, 0.35, 30, 100);
        addVein(StoneType.DIORITE,  0.06, 0.35, 30, 100);
        addVein(StoneType.ANDESITE, 0.06, 0.35, 30, 100);
        addVein(StoneType.TUFF,     0.07, 0.35, 2, 30);  // à volta da passagem para deepslate
        addVein(StoneType.CALCITE,  0.09, 0.45, 10, 60); // rara e mais pequena
    }

    // Cada pedra tem o seu próprio ruído (seed diferente), para as manchas não coincidirem
    private void addVein(StoneType type, double scale, double threshold, int minY, int maxY) {
        veins.add(new StoneVein(type, new PerlinNoise(seed * 101 + type.index()), scale, threshold, minY, maxY));
    }

    // Desenha as árvores que tocam a coluna com canto (baseX, baseZ) e lado size
    public void generateTrees(int baseX, int baseZ, int size, TreeGenerator.BlockSink sink) {
        trees.generateTrees(baseX, baseZ, size, sink);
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

        // Continentalidade: 0 = oceano, 1 = terra, valores intermédios = costa
        double continent = continentNoise.fractalBrownianMotion(x * CONTINENT_SCALE, z * CONTINENT_SCALE, 3, 0.5, 2.0);
        double land = smoothstep(OCEAN_THRESHOLD - COAST_WIDTH, OCEAN_THRESHOLD + COAST_WIDTH, continent);

        // Mistura a altura do fundo do oceano com a altura da terra, conforme o valor de "land"
        double oceanFloor = OCEAN_FLOOR + noiseValue * OCEAN_FLOOR_AMPLITUDE;
        height = oceanFloor + (height - oceanFloor) * land;

        return Math.max(1, (int) Math.round(height)); // Garante que a altura mínima seja 1
    }

    // Transição suave entre 0 (v <= edge0) e 1 (v >= edge1)
    private static double smoothstep(double edge0, double edge1, double v) {
        double t = Math.max(0.0, Math.min(1.0, (v - edge0) / (edge1 - edge0)));
        return t * t * (3 - 2 * t);
    }

    //gera lagos de lava
    public LavaLake getLavaLake(int x, int z) {
        int cellX = Math.floorDiv(x, LAVA_CELL);
        int cellZ = Math.floorDiv(z, LAVA_CELL);
        Random rnd = new Random(seed ^ (cellX * 341873128712L) ^ (cellZ * 132897987541L) ^ 0x4C415641L);

        if (rnd.nextDouble() >= LAVA_LAKE_CHANCE) return null; // Esta célula não tem lago

        // Centro, raio e profundidade do lago (sempre os mesmos para esta célula)
        int centerX = cellX * LAVA_CELL + LAVA_MARGIN + rnd.nextInt(LAVA_CELL - 2 * LAVA_MARGIN);
        int centerZ = cellZ * LAVA_CELL + LAVA_MARGIN + rnd.nextInt(LAVA_CELL - 2 * LAVA_MARGIN);
        int radius = LAVA_MIN_RADIUS + rnd.nextInt(LAVA_MAX_RADIUS - LAVA_MIN_RADIUS + 1);
        int depth = LAVA_MIN_DEPTH + rnd.nextInt(LAVA_MAX_DEPTH - LAVA_MIN_DEPTH + 1);

        // Borda irregular: o raio varia um pouco com ruído
        double dx = x - centerX, dz = z - centerZ;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double edge = radius + perlin.noise(x * 0.2, z * 0.2) * 2.0;
        if (dist >= edge) return null; // Esta coluna fica fora do lago

        // Nível da lava: 1 bloco abaixo da superfície no centro
        int level = generateTerrainHeight(centerX, centerZ) - 1;
        if (level <= SEA_LEVEL + 2) return null;  // Nada de lava na praia nem no oceano
        if (level >= PEAK_HEIGHT) return null;    // Nem no topo das montanhas

        // O terreno à volta tem de ser plano, senão a lava ficava a flutuar ou numa encosta
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int h = generateTerrainHeight(centerX + (int) Math.round(Math.cos(angle) * (radius + 2)), centerZ + (int) Math.round(Math.sin(angle) * (radius + 2)));
            if (h < level + 1 || h > level + 5) return null;
        }

        // Fundo em forma de bacia: mais fundo no centro, raso na borda
        double t = dist / edge;
        int bottom = level - (int) Math.ceil(depth * (1.0 - t * t));
        return new LavaLake(level, bottom);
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
    public byte chooseBlockId(int x, int y, int z, int surfaceHeight, Biome biome) {
       
        // Acima do terreno: água até ao nível do mar, ar daí para cima
        if (y > surfaceHeight) {
            if (biome == Biome.SNOW ) {
                return y <= SEA_LEVEL ? VoxelPalette.ICE_ID : VoxelPalette.AIR_ID;
            }
            return y <= SEA_LEVEL ? VoxelPalette.WATER_ID : VoxelPalette.AIR_ID;
        }

        boolean peak = surfaceHeight >= PEAK_HEIGHT; // Determina se o ponto é considerado um pico de montanha
        boolean snowPeak = surfaceHeight >= PEAK_HEIGHT+25;  
        int depth = surfaceHeight - y; // Calcula a profundidade do bloco em relação à superfície
        boolean bellowBeachLine = surfaceHeight <= SEA_LEVEL+2; // Determina se o ponto está abaixo do nível do mar
        // Areia/gravilha na costa e no fundo da água; no SNOW só debaixo de água (a costa fica nevada)
        // No SWAMP também: a margem fica com relva e o fundo das poças é terra
        boolean swamp = biome == Biome.SWAMP;
        boolean beach = bellowBeachLine && ((biome != Biome.SNOW && !swamp) || surfaceHeight < SEA_LEVEL);

        if (depth == 0) {
            if (snowPeak) return VoxelPalette.SNOW_ID;
            if (peak) return VoxelPalette.STONE_ID;
            if (beach) {
                if (swamp) return VoxelPalette.DIRT_ID;
                if (surfaceHeight >= SEA_LEVEL - 2) return VoxelPalette.SAND_ID;
                return VoxelPalette.GRAVEL_ID;
            }
            return biome.surfaceBlock; // Bloco de superfície do bioma
        }else if (depth <= 4) {
            if (peak) return VoxelPalette.STONE_ID;
            if (beach) {
                if (swamp) return VoxelPalette.DIRT_ID;
                if (surfaceHeight >= SEA_LEVEL - 2) return VoxelPalette.SAND_ID;
                return VoxelPalette.GRAVEL_ID;
            }
            return biome.subsurfaceBlock; // Blocos logo abaixo da superfície, conforme o bioma
        }
        if (y == 1) {
            return VoxelPalette.BEDROCK_ID;
        }

        boolean deepslate = y < DEEPSLATE_LEVEL;

        // Escolhe o tipo de minério; a variante (normal ou deepslate) depende da camada
        OreType ore = chooseOre(y);
        if (ore != null) {
            return VoxelPalette.oreId(ore, deepslate ? OrePart.DEEPSLATE_ORE : OrePart.ORE);
        }

        // Manchas de granito, diorito, andesito, tufo e calcite no meio da pedra
        StoneType vein = chooseStoneVein(x, y, z);
        if (vein != null) {
            return VoxelPalette.stoneId(vein);
        }

        return deepslate ? VoxelPalette.DEEPSLATE_ID : VoxelPalette.STONE_ID;
    }

    // Devolve a pedra da primeira mancha que contém (x,y,z), ou null se for pedra normal
    private StoneType chooseStoneVein(int x, int y, int z) {
        for (StoneVein v : veins) {
            if (y > v.minY() && y < v.maxY()
                    && v.noise().noise(x * v.scale(), y * v.scale(), z * v.scale()) > v.threshold()) {
                return v.type();
            }
        }
        return null;
    }

    // Devolve o minério a gerar nesta altura, ou null se não houver minério
    private OreType chooseOre(int y) {
        if (generateOre(y, 5, 50, 110, 0.08))  return OreType.COAL;
        if (generateOre(y, 5, 35, 64, 0.05))   return OreType.IRON;
        if (generateOre(y, 5, 20, 35, 0.03))   return OreType.GOLD;
        if (generateOre(y, 2, 10, 18, 0.015))  return OreType.DIAMOND;
        if (generateOre(y, 10, 45, 90, 0.04))  return OreType.EMERALD;
        return null;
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