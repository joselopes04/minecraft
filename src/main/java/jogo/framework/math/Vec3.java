package jogo.framework.math;

public class Vec3 implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    public float x, y, z;

    public Vec3() { this(0,0,0); }
    public Vec3(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }

    public Vec3 set(float x, float y, float z) { this.x = x; this.y = y; this.z = z; return this; }
    public Vec3 set(Vec3 other) { return set(other.x, other.y, other.z); }

    // Distância ao quadrado até 'other', só no plano XZ (ignora a altura)
    public float distSqXZ(Vec3 other) {
        float dx = x - other.x;
        float dz = z - other.z;
        return dx * dx + dz * dz;
    }

    // Distância ao quadrado até 'other' (sem raiz quadrada, para comparações)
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

