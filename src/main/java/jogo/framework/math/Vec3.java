package jogo.framework.math;

/**
 * Vetor 3D mutável e serializável, sem dependências do jME
 * (usado nas posições dos GameObjects e nas gravações).
 */
public class Vec3 implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    /** Coordenadas do vetor. */
    public float x, y, z;

    /** Cria o vetor (0, 0, 0). */
    public Vec3() { this(0,0,0); }

    /**
     * Cria um vetor com as coordenadas dadas.
     *
     * @param x coordenada x
     * @param y coordenada y
     * @param z coordenada z
     */
    public Vec3(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }

    /**
     * Altera as coordenadas deste vetor.
     *
     * @param x nova coordenada x
     * @param y nova coordenada y
     * @param z nova coordenada z
     * @return este vetor, para encadear chamadas
     */
    public Vec3 set(float x, float y, float z) { this.x = x; this.y = y; this.z = z; return this; }

    /**
     * Copia as coordenadas de outro vetor.
     *
     * @param other vetor a copiar
     * @return este vetor, para encadear chamadas
     */
    public Vec3 set(Vec3 other) { return set(other.x, other.y, other.z); }

    /**
     * Distância ao quadrado até 'other', só no plano XZ (ignora a altura).
     *
     * @param other o outro ponto
     * @return distância horizontal ao quadrado
     */
    public float distSqXZ(Vec3 other) {
        float dx = x - other.x;
        float dz = z - other.z;
        return dx * dx + dz * dz;
    }

    /**
     * Distância ao quadrado até 'other' (sem raiz quadrada, para comparações).
     *
     * @param other o outro ponto
     * @return distância 3D ao quadrado
     */
    public float distSq(Vec3 other) {
        float dx = x - other.x, dy = y - other.y, dz = z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override
    public int hashCode() {
        int hash = 7;
        hash = 31 * hash + Float.floatToIntBits(this.x);
        hash = 31 * hash + Float.floatToIntBits(this.y);
        hash = 31 * hash + Float.floatToIntBits(this.z);
        return hash;
    }
}

