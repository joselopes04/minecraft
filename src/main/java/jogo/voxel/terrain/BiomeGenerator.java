package jogo.voxel.terrain;

import static jogo.config.TerrainConfig.Biomes.*;

/**
 * Decide o bioma em cada ponto (x,z) a partir de dois mapas de Perlin: temperatura e humidade.
 */
public class BiomeGenerator {

    private static final Biome[] BIOMES = Biome.values();

    private final PerlinNoise temperatureNoise;
    private final PerlinNoise humidityNoise;

    /**
     * Cria os mapas de temperatura e humidade a partir da seed do mundo.
     *
     * @param seed seed do mundo
     */
    public BiomeGenerator(long seed) {
        // Seeds diferentes da do relevo para os mapas serem independentes
        this.temperatureNoise = new PerlinNoise(seed*67);
        this.humidityNoise = new PerlinNoise(seed*53);
    }

    /**
     * Peso de cada bioma (pela ordem de Biome.values()) no ponto (x,z). Os pesos somam 1.
     *
     * @param x coordenada x do mundo
     * @param z coordenada z do mundo
     * @return um peso por bioma, todos a somar 1
     */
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

    /**
     * Bioma dominante (o de maior peso) no ponto (x,z).
     *
     * @param x coordenada x do mundo
     * @param z coordenada z do mundo
     * @return o bioma com mais peso nesse ponto
     */
    public Biome getBiome(int x, int z) {
        return dominantBiome(getWeights(x, z));
    }

    /**
     * Bioma com o maior peso.
     *
     * @param weights pesos pela ordem de {@link #biomes()}
     * @return o bioma de maior peso
     */
    public static Biome dominantBiome(double[] weights) {
        int best = 0;
        for (int i = 1; i < weights.length; i++) {
            if (weights[i] > weights[best]) best = i;
        }
        return BIOMES[best];
    }

    /**
     * Todos os biomas, pela mesma ordem dos pesos de {@link #getWeights(int, int)}.
     *
     * @return o array partilhado de biomas (não alterar)
     */
    public static Biome[] biomes() {
        return BIOMES;
    }
}
