package jogo.voxel;

import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;

import java.util.Arrays;

public class MeshBuilder {
    // Arrays primitivos que crescem quando enchem (sem boxing de Float/Integer)
    private float[] positions = new float[3 * 256];
    private float[] normals   = new float[3 * 256];
    private float[] uvs       = new float[2 * 256];
    private float[] colors    = new float[4 * 256];
    private int[]   indices   = new int[6 * 64];
    private int vertexCount = 0;
    private int indexCount = 0;

    // UVs dos 4 cantos da face atual: [u00,v00, u01,v01, u11,v11, u10,v10]
    private final float[] faceUV = new float[8];

    // Optional: enable per-block UV randomization for variety
    private boolean randomizeUV = false;
    public void setRandomizeUV(boolean randomizeUV) {
        this.randomizeUV = randomizeUV;
    }

    /** true se ainda não foi adicionada nenhuma face. */
    public boolean isEmpty() { return indexCount == 0; }

    private void ensureVertexCapacity(int extra) {
        int needed = vertexCount + extra;
        if (needed * 3 > positions.length) {
            int cap = Math.max(needed, vertexCount * 2);
            positions = Arrays.copyOf(positions, cap * 3);
            normals   = Arrays.copyOf(normals, cap * 3);
            uvs       = Arrays.copyOf(uvs, cap * 2);
            colors    = Arrays.copyOf(colors, cap * 4);
        }
    }

    private void ensureIndexCapacity(int extra) {
        int needed = indexCount + extra;
        if (needed > indices.length) {
            indices = Arrays.copyOf(indices, Math.max(needed, indices.length * 2));
        }
    }

    private int vertex(float px, float py, float pz, float nx, float ny, float nz, float u, float v, float shade) {
        ensureVertexCapacity(1);
        int i = vertexCount++;
        int p = i * 3, t = i * 2, c = i * 4;
        positions[p] = px; positions[p + 1] = py; positions[p + 2] = pz;
        normals[p] = nx;   normals[p + 1] = ny;   normals[p + 2] = nz;
        uvs[t] = u; uvs[t + 1] = v;
        // O 'shade' define o quão claro ou escuro o vértice é
        colors[c] = shade; colors[c + 1] = shade; colors[c + 2] = shade; colors[c + 3] = 1.0f;
        return i;
    }

    /** Dois triângulos CCW a partir de 4 vértices consecutivos. */
    private void quadIndices(int i0) {
        ensureIndexCapacity(6);
        indices[indexCount++] = i0; indices[indexCount++] = i0 + 1; indices[indexCount++] = i0 + 2;
        indices[indexCount++] = i0; indices[indexCount++] = i0 + 2; indices[indexCount++] = i0 + 3;
    }

    public int addVertex(Vector3f p, Vector3f n, Vector2f uv, float shade) {
        return vertex(p.x, p.y, p.z, n.x, n.y, n.z, uv.x, uv.y, shade);
    }

    // Mantido caso algo no projeto chame sem o shade (usa 1.0f como padrão)
    public int addVertex(Vector3f p, Vector3f n, Vector2f uv) {
        return addVertex(p, n, uv, 1.0f);
    }

    public void addQuad(Vector3f v0, Vector3f v1, Vector3f v2, Vector3f v3, Vector3f n) {
        ensureVertexCapacity(4);
        int i0 = vertex(v0.x, v0.y, v0.z, n.x, n.y, n.z, 0, 0, 1f);
        vertex(v1.x, v1.y, v1.z, n.x, n.y, n.z, 0, 1, 1f);
        vertex(v2.x, v2.y, v2.z, n.x, n.y, n.z, 1, 1, 1f);
        vertex(v3.x, v3.y, v3.z, n.x, n.y, n.z, 1, 0, 1f);
        quadIndices(i0);
    }

    /** Quad com UVs vindos de faceUV (sa..sd = índice do canto: 0=00, 1=01, 2=11, 3=10). */
    private void quad(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz,
                      Vector3f n, int sa, int sb, int sc, int sd, float shade) {
        ensureVertexCapacity(4);
        int i0 = vertex(ax, ay, az, n.x, n.y, n.z, faceUV[sa * 2], faceUV[sa * 2 + 1], shade);
        vertex(bx, by, bz, n.x, n.y, n.z, faceUV[sb * 2], faceUV[sb * 2 + 1], shade);
        vertex(cx, cy, cz, n.x, n.y, n.z, faceUV[sc * 2], faceUV[sc * 2 + 1], shade);
        vertex(dx, dy, dz, n.x, n.y, n.z, faceUV[sd * 2], faceUV[sd * 2 + 1], shade);
        quadIndices(i0);
    }

    /** Igual ao antigo transformUV, mas escreve em faceUV em vez de criar Vector2f. */
    private void setCornerUV(int slot, float u, float v, int rot, boolean flipU, boolean flipV) {
        // Apply flips first
        if (flipU) u = 1f - u;
        if (flipV) v = 1f - v;
        // Apply rotation in 90-degree steps around center (0.5,0.5)
        float cu = u - 0.5f, cv = v - 0.5f, ru, rv;
        switch (rot & 3) {
            case 1 -> { ru = cv;  rv = -cu; } // 90 deg
            case 2 -> { ru = -cu; rv = -cv; } // 180 deg
            case 3 -> { ru = -cv; rv = cu;  } // 270 deg
            default -> { ru = cu; rv = cv;  } // 0 deg
        }
        faceUV[slot * 2] = ru + 0.5f;
        faceUV[slot * 2 + 1] = rv + 0.5f;
    }

    public void addVoxelFace(int x, int y, int z, Face face) {
        addVoxelFace(x, y, z, face, 0f);
    }

    /** @param inset recuo das faces laterais para dentro do bloco (não afeta topo nem fundo) */
    public void addVoxelFace(int x, int y, int z, Face face, float inset) {
        float xf = x, yf = y, zf = z;

        // Fatores de luz idênticos ao Minecraft vanilla:
        float shade = switch (face) {
            case PY -> 1.0f;     // Topo (100% de luz)
            case PZ, NZ -> 0.8f; // Frente / Trás (80%)
            case PX, NX -> 0.6f; // Lados Leste / Oeste (60%)
            case NY -> 0.5f;     // Fundo / Baixo (50%)
        };

        int rot = 0; boolean flipU = false; boolean flipV = false;
        if (randomizeUV) {
            int h = hash3(x, y, z);
            rot = (h) & 3;                 // 0,1,2,3 => 0/90/180/270 deg
            flipU = ((h >>> 2) & 1) != 0;  // boolean
            flipV = ((h >>> 3) & 1) != 0;  // boolean
        }

        // Base UVs for a unit face
        setCornerUV(0, 0f, 0f, rot, flipU, flipV); // uv00
        setCornerUV(1, 0f, 1f, rot, flipU, flipV); // uv01
        setCornerUV(2, 1f, 1f, rot, flipU, flipV); // uv11
        setCornerUV(3, 1f, 0f, rot, flipU, flipV); // uv10

        switch (face) {
            case PX -> addQuadUV(
                    new Vector3f(xf+1-inset, yf,   zf  ), new Vector3f(xf+1-inset, yf+1, zf  ), new Vector3f(xf+1-inset, yf+1, zf+1), new Vector3f(xf+1-inset, yf,   zf+1), FaceNormals.PX,
                    uv00, uv01, uv11, uv10, shade
            );
            case NX -> addQuadUV(
                    new Vector3f(xf+inset, yf,   zf+1), new Vector3f(xf+inset, yf+1, zf+1), new Vector3f(xf+inset, yf+1, zf  ), new Vector3f(xf+inset, yf,   zf  ), FaceNormals.NX,
                    uv00, uv01, uv11, uv10, shade
            );
            case PY -> addQuadUV(
                    new Vector3f(xf,   yf+1, zf  ), new Vector3f(xf,   yf+1, zf+1), new Vector3f(xf+1, yf+1, zf+1), new Vector3f(xf+1, yf+1, zf  ), FaceNormals.PY,
                    uv00, uv01, uv11, uv10, shade
            );
            case NY -> addQuadUV(
                    new Vector3f(xf+1, yf,   zf  ), new Vector3f(xf+1, yf,   zf+1), new Vector3f(xf,   yf,   zf+1), new Vector3f(xf,   yf,   zf  ), FaceNormals.NY,
                    uv00, uv01, uv11, uv10, shade
            );
            case PZ -> addQuadUV(
                    new Vector3f(xf,   yf,   zf+1-inset), new Vector3f(xf+1, yf,   zf+1-inset), new Vector3f(xf+1, yf+1, zf+1-inset), new Vector3f(xf,   yf+1, zf+1-inset), FaceNormals.PZ,
                    uv00, uv10, uv11, uv01, shade
            );
            case NZ -> addQuadUV(
                    new Vector3f(xf+1, yf,   zf+inset), new Vector3f(xf,   yf,   zf+inset), new Vector3f(xf,   yf+1, zf+inset), new Vector3f(xf+1, yf+1, zf+inset), FaceNormals.NZ,
                    uv00, uv10, uv11, uv01, shade
            );
        }
    }

    private static int hash3(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        // Finalize mix
        h ^= (h >>> 13);
        h *= 0x5bd1e995;
        h ^= (h >>> 15);
        return h;
    }

    public Mesh build() {
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, Arrays.copyOf(positions, vertexCount * 3));
        mesh.setBuffer(VertexBuffer.Type.Normal,   3, Arrays.copyOf(normals, vertexCount * 3));
        mesh.setBuffer(VertexBuffer.Type.TexCoord, 2, Arrays.copyOf(uvs, vertexCount * 2));
        mesh.setBuffer(VertexBuffer.Type.Color,    4, Arrays.copyOf(colors, vertexCount * 4));
        mesh.setBuffer(VertexBuffer.Type.Index,    3, Arrays.copyOf(indices, indexCount));
        mesh.updateBound();
        mesh.updateCounts();
        return mesh;
    }

    public enum Face { PX, NX, PY, NY, PZ, NZ }

    public static class FaceNormals {
        public static final Vector3f PX = new Vector3f(1,0,0);
        public static final Vector3f NX = new Vector3f(-1,0,0);
        public static final Vector3f PY = new Vector3f(0,1,0);
        public static final Vector3f NY = new Vector3f(0,-1,0);
        public static final Vector3f PZ = new Vector3f(0,0,1);
        public static final Vector3f NZ = new Vector3f(0,0,-1);
    }
}
