package jogo.voxel.terrain;

import java.util.Random;

/**
 * Ruído de Perlin 2D e 3D determinístico (a mesma seed dá sempre o mesmo terreno),
 * com soma de oitavas (fractal Brownian motion) para relevo mais natural.
 */
public class PerlinNoise {

    /** Tabela de permutação: baralhada primeiro e duplicada depois (evita overflow em X+1). */
    private final int[] permutation = new int[512];

    /**
     * Cria o gerador, baralhando a tabela de permutação com a seed.
     *
     * @param seed seed do ruído
     */
    public PerlinNoise(long seed) {
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) p[i] = i;

        // Fisher-Yates com Random(seed) em vez de Math.random()
        Random rnd = new Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int tmp = p[i]; p[i] = p[j]; p[j] = tmp;
        }
        // Baralhar e só depois duplicar
        for (int i = 0; i < 512; i++) permutation[i] = p[i & 255];
    }

    //Curva de suavização para interpolação
    private static double fade(double t) {
        return ((6 * t - 15) * t + 10) * t * t * t;
    }

    // Interpolação linear entre a1 e a2, com t em [0,1]
    private static double linearInterpolation (double t, double a1, double a2) {
        return a1 + t * (a2 - a1);
    }

    // Calcula o produto escalar entre o vetor de gradiente e o vetor de deslocamento (dx, dy)
    private static double dotConstantVector(int value, double dx, double dy) {
        switch (value & 3) {
            case 0:  return  dx + dy;
            case 1:  return -dx + dy;
            case 2:  return -dx - dy;
            default: return  dx - dy;
        }
    }

    /**
     * Calcula o valor do ruído Perlin para a posição (x,y), o valor está entre -1 e 1.
     *
     * @param x coordenada x (no espaço do ruído)
     * @param y coordenada y (no espaço do ruído)
     * @return valor do ruído, entre -1 e 1
     */
    public double noise(double x, double y) {
        double floorX = Math.floor(x);
        double floorY = Math.floor(y);

        int X = (int) floorX & 255;   // célula da grelha (canto inferior esquerdo)
        int Y = (int) floorY & 255;
        double xf = x - floorX;       // posição dentro da célula [0, 1)
        double yf = y - floorY;

        // Valor da tabela para cada um dos 4 cantos (mesmo canto => mesmo valor)
        int valueTopRight = permutation[permutation[X + 1] + Y + 1];
        int valueTopLeft = permutation[permutation[X] + Y + 1];
        int valueBottomRight = permutation[permutation[X + 1] + Y];
        int valueBottomLeft = permutation[permutation[X] + Y];

        double dotTopRight = dotConstantVector(valueTopRight,xf - 1.0, yf - 1.0);
        double dotTopLeft = dotConstantVector(valueTopLeft,xf, yf - 1.0);
        double dotBottomRight = dotConstantVector(valueBottomRight, xf - 1.0, yf);
        double dotBottomLeft = dotConstantVector(valueBottomLeft, xf, yf);

        double u = fade(xf);
        double v = fade(yf);

        return linearInterpolation (u,
                linearInterpolation (v, dotBottomLeft,  dotTopLeft),
                linearInterpolation (v, dotBottomRight, dotTopRight));
    }

    // Produto escalar com um dos 12 gradientes 3D (arestas de um cubo), escolhido pelo hash
    private static double dotConstantVector3D(int hash, double dx, double dy, double dz) {
        int h = hash & 15;
        double u = h < 8 ? dx : dy;
        double v = h < 4 ? dy : (h == 12 || h == 14 ? dx : dz);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }

    /**
     * Ruído Perlin 3D na posição (x,y,z) (usado para as manchas de pedra).
     *
     * @param x coordenada x (no espaço do ruído)
     * @param y coordenada y (no espaço do ruído)
     * @param z coordenada z (no espaço do ruído)
     * @return valor do ruído, aproximadamente entre -1 e 1
     */
    public double noise(double x, double y, double z) {
        double floorX = Math.floor(x), floorY = Math.floor(y), floorZ = Math.floor(z);
        int X = (int) floorX & 255, Y = (int) floorY & 255, Z = (int) floorZ & 255; // célula da grelha
        double xf = x - floorX, yf = y - floorY, zf = z - floorZ;                  // posição dentro da célula

        // Valor da tabela para cada um dos 8 cantos do cubo
        int a = permutation[X] + Y, b = permutation[X + 1] + Y;
        int aa = permutation[a] + Z, ab = permutation[a + 1] + Z;
        int ba = permutation[b] + Z, bb = permutation[b + 1] + Z;

        double u = fade(xf), v = fade(yf), w = fade(zf);

        // Interpola primeiro em x (4 arestas), depois em y (2 faces) e por fim em z
        double x1 = linearInterpolation(u, dotConstantVector3D(permutation[aa], xf, yf, zf),
                                           dotConstantVector3D(permutation[ba], xf - 1, yf, zf));
        double x2 = linearInterpolation(u, dotConstantVector3D(permutation[ab], xf, yf - 1, zf),
                                           dotConstantVector3D(permutation[bb], xf - 1, yf - 1, zf));
        double x3 = linearInterpolation(u, dotConstantVector3D(permutation[aa + 1], xf, yf, zf - 1),
                                           dotConstantVector3D(permutation[ba + 1], xf - 1, yf, zf - 1));
        double x4 = linearInterpolation(u, dotConstantVector3D(permutation[ab + 1], xf, yf - 1, zf - 1),
                                           dotConstantVector3D(permutation[bb + 1], xf - 1, yf - 1, zf - 1));
        return linearInterpolation(w, linearInterpolation(v, x1, x2), linearInterpolation(v, x3, x4));
    }

    /**
     * Combina as várias oitavas de ruído Perlin para criar um padrão mais complexo e natural.
     *
     * @param x coordenada x (no espaço do ruído)
     * @param y coordenada y (no espaço do ruído)
     * @param octaves número de oitavas somadas (maior que 0)
     * @param persistence peso de cada oitava em relação à anterior
     * @param lacunarity frequência de cada oitava em relação à anterior
     * @return valor do ruído, em [-1, 1]
     * @throws IllegalArgumentException se octaves for 0 ou negativo
     */
    public double fractalBrownianMotion(double x, double y, int octaves, double persistence, double lacunarity) {
        // Sem oitavas o ciclo não corre e o resultado seria 0.0 / 0.0 = NaN (terreno errado sem aviso)
        if (octaves <= 0) {
            throw new IllegalArgumentException("octaves tem de ser > 0 (recebido: " + octaves + ")");
        }
        double result = 0.0;
        double amplitude = 1.0;
        double frequency = 1.0;
        double maxAmplitude = 0.0;

        for (int i = 0; i < octaves; i++) {
            result += amplitude * noise(x * frequency, y * frequency);
            maxAmplitude += amplitude;
            amplitude *= persistence;   // artigo: 0.5
            frequency *= lacunarity;    // artigo: 2.0
        }
        return result / maxAmplitude;
    }
}