package jogo.voxel;

/**
 * Posição de uma coluna de chunks no plano XZ (em unidades de chunk, não de blocos).
 *
 * @param x coordenada x da coluna
 * @param z coordenada z da coluna
 */
public record ChunkPos(int x, int z) implements java.io.Serializable {

    /**
     * Distância ao quadrado (para ordenar: carregar primeiro o que está mais perto).
     *
     * @param o a outra coluna
     * @return dx² + dz², em chunks
     */
    public int distSq(ChunkPos o) {
        int dx = x - o.x, dz = z - o.z;
        return dx * dx + dz * dz;
    }

    /**
     * Distância "quadrada" (máximo de |dx|, |dz|): define o quadrado de colunas carregadas.
     *
     * @param o a outra coluna
     * @return max(|dx|, |dz|), em chunks
     */
    public int chebyshevDistance(ChunkPos o) {
        return Math.max(Math.abs(x - o.x), Math.abs(z - o.z));
    }
}
