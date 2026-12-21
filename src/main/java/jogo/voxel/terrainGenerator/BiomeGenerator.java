package jogo.voxel.terrainGenerator;

// Decide o bioma em cada ponto (x,z) a partir de dois mapas de Perlin: temperatura e humidade.
public class BiomeGenerator {

    private static final Biome[] BIOMES = Biome.values();

    // Frequência muito baixa (comparada com o relevo) para os biomas terem centenas de blocos
    private static final double BIOME_SCALE = 0.0015;
    private static final int OCTAVES = 3;
    private static final double PERSISTENCE = 0.5;
    private static final double LACUNARITY = 2.0;

    // Quanto maior, mais estreitas as transições entre biomas
    private static final double BLEND_POWER = 4.0;

    private final PerlinNoise temperatureNoise;
    private final PerlinNoise humidityNoise;

    public BiomeGenerator(long seed) {
        // Seeds diferentes da do relevo para os mapas serem independentes
        this.temperatureNoise = new PerlinNoise(seed*67);
        this.humidityNoise = new PerlinNoise(seed*53);
    }

    // Peso de cada bioma (pela ordem de Biome.values()) no ponto (x,z). Os pesos somam 1.
    public double[] getWeights(int x, int z) {
        double t = temperatureNoise.fractalBrownianMotion(x * BIOME_SCALE, z * BIOME_SCALE, OCTAVES, PERSISTENCE, LACUNARITY);
        double h = humidityNoise.fractalBrownianMotion(x * BIOME_SCALE, z * BIOME_SCALE, OCTAVES, PERSISTENCE, LACUNARITY);

        double[] weights = new double[BIOMES.length];
        double total = 0.0;
        for (int i = 0; i < BIOMES.length; i++) {
            double dt = t - BIOMES[i].temperature;
            double dh = h - BIOMES[i].humidity;
            double distance = Math.sqrt(dt * dt + dh * dh);
            // Quanto mais perto do centro do bioma, maior o peso
            weights[i] = 1.0 / (Math.pow(distance, BLEND_POWER) + 1e-4);
            total += weights[i];
        }
        for (int i = 0; i < weights.length; i++) weights[i] /= total;
        return weights;
    }

    // Bioma dominante (o de maior peso) no ponto (x,z)
    public Biome getBiome(int x, int z) {
        return dominant(getWeights(x, z));
    }

    // Bioma com o maior peso
    public static Biome dominant(double[] weights) {
        int best = 0;
        for (int i = 1; i < weights.length; i++) {
            if (weights[i] > weights[best]) best = i;
        }
        return BIOMES[best];
    }

    public static Biome[] biomes() {
        return BIOMES;
    }
}
