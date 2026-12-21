package jogo.voxel;

/** Posição de uma coluna de chunks no plano XZ (em unidades de chunk, não de blocos). */
public record ChunkPos(int x, int z) implements java.io.Serializable {

    /** Distância ao quadrado (para ordenar: carregar primeiro o que está mais perto). */
    public int distSq(ChunkPos o) {
        int dx = x - o.x, dz = z - o.z;
        return dx * dx + dz * dz;
    }

    /** Distância "quadrada" (máximo de |dx|, |dz|): define o quadrado de colunas carregadas. */
    public int chebyshev(ChunkPos o) {
        return Math.max(Math.abs(x - o.x), Math.abs(z - o.z));
    }
}
