package jogo.voxel;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.texture.Texture2D;

import jogo.WorldConfig;
import jogo.interaction.BlockPos;
import jogo.inventory.Container;
import jogo.util.ProcTextures;
import jogo.voxel.terrainGenerator.TerrainGenerator;


public class VoxelWorld {
    private final AssetManager assetManager;
    private final int sizeX, sizeY, sizeZ;
    private final VoxelPalette palette;

    private final Node node = new Node("VoxelWorld");
    private final Map<Byte, Geometry> geoms = new HashMap<>();
    private final Map<Byte, Material> materials = new HashMap<>();

    // Mapa de metadados dinâmicos: associa coordenadas de blocos (BlockPos) aos seus inventários (Container).
    // Permite que os blocos voxel (que internamente são apenas bytes de ID) possuam estado e inventário.
    private final Map<BlockPos, Container> containers = new HashMap<>();

    private boolean lit = true;       // Shading: On by default
    private boolean wireframe = false; // Wireframe: Off by default
    private boolean culling = true;   // Culling: On by default

    //Criar o objeto TerrainGenerator com uma seed fixa para gerar o terreno
    private final TerrainGenerator terrainGenerator;

    // Chunked world data
    private final int chunkSize = Chunk.SIZE;
    private final int chunkCountX, chunkCountY, chunkCountZ;
    private final Chunk[][][] chunks;

    public VoxelWorld(AssetManager assetManager, int sizeX, int sizeY, int sizeZ,  TerrainGenerator terrainGenerator) {
        this.assetManager = assetManager;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.palette = VoxelPalette.defaultPalette();
        this.terrainGenerator = terrainGenerator;
        // Remove old vox array
        // this.vox = new byte[sizeX][sizeY][sizeZ];
        this.chunkCountX = (int)Math.ceil(sizeX / (float)chunkSize);
        this.chunkCountY = (int)Math.ceil(sizeY / (float)chunkSize);
        this.chunkCountZ = (int)Math.ceil(sizeZ / (float)chunkSize);
        this.chunks = new Chunk[chunkCountX][chunkCountY][chunkCountZ];
        for (int cx = 0; cx < chunkCountX; cx++)
            for (int cy = 0; cy < chunkCountY; cy++)
                for (int cz = 0; cz < chunkCountZ; cz++)
                    chunks[cx][cy][cz] = new Chunk(cx, cy, cz);
        initMaterials();
    }

    // Helper to get chunk and local coordinates
    private Chunk getChunk(int x, int y, int z) {
        int cx = x / chunkSize;
        int cy = y / chunkSize;
        int cz = z / chunkSize;
        if (cx < 0 || cy < 0 || cz < 0 || cx >= chunkCountX || cy >= chunkCountY || cz >= chunkCountZ) return null;
        return chunks[cx][cy][cz];
    }
    private int lx(int x) { return x % chunkSize; }
    private int ly(int y) { return y % chunkSize; }
    private int lz(int z) { return z % chunkSize; }

    public byte getBlock(int x, int y, int z) {
        if (!inBounds(x, y, z)) return VoxelPalette.AIR_ID;
        Chunk c = getChunk(x, y, z);
        if (c == null) return VoxelPalette.AIR_ID;
        return c.get(lx(x), ly(y), lz(z));
    }
    public void setBlock(int x, int y, int z, byte id) {
        Chunk c = getChunk(x, y, z);
        if (c != null) {
            c.set(lx(x), ly(y), lz(z), id);
            c.markDirty();
            // If on chunk edge, mark neighbor dirty
            if (lx(x) == 0) markNeighborChunkDirty(x-1, y, z);
            if (lx(x) == chunkSize-1) markNeighborChunkDirty(x+1, y, z);
            if (ly(y) == 0) markNeighborChunkDirty(x, y-1, z);
            if (ly(y) == chunkSize-1) markNeighborChunkDirty(x, y+1, z);
            if (lz(z) == 0) markNeighborChunkDirty(x, y, z-1);
            if (lz(z) == chunkSize-1) markNeighborChunkDirty(x, y, z+1);
        }
    }

    private void markNeighborChunkDirty(int x, int y, int z) {
        Chunk n = getChunk(x, y, z);
        if (n != null) n.markDirty();
    }

    public boolean breakAt(int x, int y, int z) {
        if (!inBounds(x,y,z)) return false;
        setBlock(x, y, z, VoxelPalette.AIR_ID);
        // Quando um bloco é destruído, liberta o contentor/inventário associado a essa posição
        removeContainer(new BlockPos(x, y, z));
        return true;
    }

    /**
     * Obtém o contentor associado à posição ou cria um novo com o título e tamanho indicados.
     */
    public Container getOrCreateContainer(BlockPos pos, String title, int slots) {
        return containers.computeIfAbsent(pos, p -> new Container(title, slots));
    }

    /**
     * Obtém o contentor existente numa posição específica (ou null se não existir).
     */
    public Container getContainer(BlockPos pos) {
        return containers.get(pos);
    }

    /**
     * Remove o contentor associado à posição (neste caso, quando o mesmo é destruído).
     */
    public void removeContainer(BlockPos pos) {
        containers.remove(pos);
    }

    /** Copia todos os blocos do mundo para um array (para gravar). */
    public byte[] exportBlocks() {
        byte[] data = new byte[sizeX * sizeY * sizeZ];
        int i = 0;
        for (int x = 0; x < sizeX; x++)
            for (int y = 0; y < sizeY; y++)
                for (int z = 0; z < sizeZ; z++)
                    data[i++] = getBlock(x, y, z);
        return data;
    }

    /** Põe os blocos guardados no mundo (em vez de generateLayers). */
    public void importBlocks(byte[] data) {
        int i = 0;
        for (int x = 0; x < sizeX; x++)
            for (int y = 0; y < sizeY; y++)
                for (int z = 0; z < sizeZ; z++)
                    setBlock(x, y, z, data[i++]);
    }

    /** Os inventários dos baús, para gravar e carregar. */
    public Map<BlockPos, Container> getContainers() {
        return containers;
    }

    /**
     * Retorna o VoxelBlockType presente nas coordenadas inteiras fornecidas,
     * convertendo o ID do bloco através da paleta do mundo.
     */
    public VoxelBlockType getBlockType(int x, int y, int z) {
        return palette.get(getBlock(x, y, z));
    }

    /** A célula está dentro do mundo e não é sólida (ar ou água)? */
    public boolean canFallInto(int x, int y, int z) {
        if (!inBounds(x, y, z)) return false; // protege contra y = -1 (setBlock não valida limites)
        return !palette.get(getBlock(x, y, z)).isSolid();
    }

    /**
     * Faz cair instantaneamente o bloco com gravidade em (x,y,z) e toda a
     * coluna de blocos com gravidade que estiver por cima dele.
     * @return true se algum bloco mudou (é preciso reconstruir chunks/física).
     */
    public boolean applyGravity(int x, int y, int z) {
        boolean changed = false;
        // Sobe pela coluna enquanto houver blocos com gravidade (areia empilhada)
        while (inBounds(x, y, z) && getBlockType(x, y, z).hasGravity()) {
            int landY = y;
            while (canFallInto(x, landY - 1, z)) landY--; // desce até encontrar chão
            if (landY != y) {
                byte id = getBlock(x, y, z);
                setBlock(x, y, z, VoxelPalette.AIR_ID); // o sítio de onde saiu fica vazio
                setBlock(x, landY, z, id);              // substitui o ar/água onde aterra
                changed = true;
            }
            y++;
        }
        return changed;
    }

    public Node getNode() { return node; }

   //Gera as camadas do terreno com base na altura da superfície e na posição (x, y, z)
    public void generateLayers() {
    // Percorre todas as posições do mundo (x,z)
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {
                int surfaceHeight = terrainGenerator.getSurfaceHeight(x, z); // Recebe a altura do bloco sólido mais alto no ponto (x,z)
                int maxBlockY = Math.min(terrainGenerator.getHighestBlockY(surfaceHeight), sizeY - 1); // Maior y não-ar desta coluna, garantindo que não ultrapassa a altura máxima do mundo
                for (int y = 0; y <= maxBlockY; y++) { //Percorre as posições de y do mundo
                    byte blockId = terrainGenerator.getBlockIdAt(y, surfaceHeight); // Recebe o ID do bloco sólido mais alto
                    if (blockId != VoxelPalette.AIR_ID) setBlock(x, y, z, blockId); // Se o bloco não for ar, define o bloco na posição 
                }
            }
        }
    }

    public int getTopSolidY(int x, int z) {
        if (x < 0 || z < 0 || x >= sizeX || z >= sizeZ) return -1;
        for (int y = sizeY - 1; y >= 0; y--) {
            if (palette.get(getBlock(x, y, z)).isSolid()) return y;
        }
        return -1;
    }

    public Vector3f getRecommendedSpawn() {
        int cx = sizeX / 2;
        int cz = sizeZ / 2;
        int ty = getTopSolidY(cx, cz);
        if (ty < 0) ty = WorldConfig.Terrain.SPAWN_LEVEL;
        return new Vector3f(cx + 0.5f, ty + 3.0f, cz + 0.5f);
    }

    private void initMaterials() {
        // Single material for STONE blocks
        Texture2D tex = ProcTextures.checker(128, 4, ColorRGBA.Gray, ColorRGBA.DarkGray);
        materials.put(VoxelPalette.STONE_ID, makeLitTex(tex, 0.08f, 16f));
    }

    private Material makeLitTex(Texture2D tex, float spec, float shininess) {
        Material m = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        m.setTexture("DiffuseMap", tex);
        m.setBoolean("UseMaterialColors", true);
        m.setColor("Diffuse", ColorRGBA.White);
        m.setColor("Specular", ColorRGBA.White.mult(spec));
        m.setFloat("Shininess", shininess);
        applyRenderFlags(m);
        return m;
    }

    private void applyRenderFlags(Material m) {
        m.getAdditionalRenderState().setFaceCullMode(culling ? RenderState.FaceCullMode.Back : RenderState.FaceCullMode.Off);
        m.getAdditionalRenderState().setWireframe(wireframe);
    }

    public void buildMeshes() {
        node.detachAllChildren();
        for (int cx = 0; cx < chunkCountX; cx++) {
            for (int cy = 0; cy < chunkCountY; cy++) {
                for (int cz = 0; cz < chunkCountZ; cz++) {
                    Chunk chunk = chunks[cx][cy][cz];
                    chunk.buildMesh(assetManager, palette);
                    node.attachChild(chunk.getNode());
                }
            }
        }
    }

    public void buildPhysics(PhysicsSpace space) {
        // Build per-chunk static rigid bodies instead of a single world body
        if (space == null) return;
        for (int cx = 0; cx < chunkCountX; cx++) {
            for (int cy = 0; cy < chunkCountY; cy++) {
                for (int cz = 0; cz < chunkCountZ; cz++) {
                    Chunk chunk = chunks[cx][cy][cz];
                    chunk.updatePhysics(space);
                }
            }
        }
    }

    public Optional<Vector3i> pickFirstSolid(Camera cam, float maxDistance) {
        // DDA grid traversal
        Vector3f origin = cam.getLocation();
        Vector3f dir = cam.getDirection().normalize();

        // start cell
        int x = (int) Math.floor(origin.x);
        int y = (int) Math.floor(origin.y);
        int z = (int) Math.floor(origin.z);

        float tMaxX, tMaxY, tMaxZ;
        float tDeltaX, tDeltaY, tDeltaZ;
        int stepX = dir.x > 0 ? 1 : -1;
        int stepY = dir.y > 0 ? 1 : -1;
        int stepZ = dir.z > 0 ? 1 : -1;

        float nextVoxelBoundaryX = x + (stepX > 0 ? 1 : 0);
        float nextVoxelBoundaryY = y + (stepY > 0 ? 1 : 0);
        float nextVoxelBoundaryZ = z + (stepZ > 0 ? 1 : 0);

        tMaxX = (dir.x != 0) ? (nextVoxelBoundaryX - origin.x) / dir.x : Float.POSITIVE_INFINITY;
        tMaxY = (dir.y != 0) ? (nextVoxelBoundaryY - origin.y) / dir.y : Float.POSITIVE_INFINITY;
        tMaxZ = (dir.z != 0) ? (nextVoxelBoundaryZ - origin.z) / dir.z : Float.POSITIVE_INFINITY;

        tDeltaX = (dir.x != 0) ? stepX / dir.x : Float.POSITIVE_INFINITY;
        tDeltaY = (dir.y != 0) ? stepY / dir.y : Float.POSITIVE_INFINITY;
        tDeltaZ = (dir.z != 0) ? stepZ / dir.z : Float.POSITIVE_INFINITY;

        float t = 0f;
        if (inBounds(x,y,z) && isSolid(x,y,z)) return Optional.of(new Vector3i(x,y,z));

        while (t <= maxDistance) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) { x += stepX; t = tMaxX; tMaxX += tDeltaX; }
                else { z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; }
            } else {
                if (tMaxY < tMaxZ) { y += stepY; t = tMaxY; tMaxY += tDeltaY; }
                else { z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; }
            }
            if (!inBounds(x,y,z)) { if (t > maxDistance) break; continue; }
            if (isSolid(x,y,z)) return Optional.of(new Vector3i(x,y,z));
        }
        return Optional.empty();
    }

    /**
     * Determina a célula de ar imediatamente adjacente à face do bloco sólido que o jogador está a olhar,
     * para permitir colocar um novo bloco nessa posição.
     * Utiliza a mesma travessia DDA de {@link #pickFirstSolid(Camera, float)}, guardando a última
     * célula vazia atravessada (prevX, prevY, prevZ) antes de atingir o bloco sólido.
     */
    public Optional<Vector3i> pickPlaceTarget(Camera cam, float maxDistance) {
        Vector3f origin = cam.getLocation();
        Vector3f dir = cam.getDirection().normalize();

        int x = (int) Math.floor(origin.x);
        int y = (int) Math.floor(origin.y);
        int z = (int) Math.floor(origin.z);

        int stepX = dir.x > 0 ? 1 : -1;
        int stepY = dir.y > 0 ? 1 : -1;
        int stepZ = dir.z > 0 ? 1 : -1;

        float nextVoxelBoundaryX = x + (stepX > 0 ? 1 : 0);
        float nextVoxelBoundaryY = y + (stepY > 0 ? 1 : 0);
        float nextVoxelBoundaryZ = z + (stepZ > 0 ? 1 : 0);

        float tMaxX = (dir.x != 0) ? (nextVoxelBoundaryX - origin.x) / dir.x : Float.POSITIVE_INFINITY;
        float tMaxY = (dir.y != 0) ? (nextVoxelBoundaryY - origin.y) / dir.y : Float.POSITIVE_INFINITY;
        float tMaxZ = (dir.z != 0) ? (nextVoxelBoundaryZ - origin.z) / dir.z : Float.POSITIVE_INFINITY;

        float tDeltaX = (dir.x != 0) ? stepX / dir.x : Float.POSITIVE_INFINITY;
        float tDeltaY = (dir.y != 0) ? stepY / dir.y : Float.POSITIVE_INFINITY;
        float tDeltaZ = (dir.z != 0) ? stepZ / dir.z : Float.POSITIVE_INFINITY;

        float t = 0f;
        if (inBounds(x, y, z) && isSolid(x, y, z)) return Optional.empty();

        while (t <= maxDistance) {
            int prevX = x;
            int prevY = y;
            int prevZ = z;

            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) { x += stepX; t = tMaxX; tMaxX += tDeltaX; }
                else { z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; }
            } else {
                if (tMaxY < tMaxZ) { y += stepY; t = tMaxY; tMaxY += tDeltaY; }
                else { z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; }
            }
            if (!inBounds(x, y, z)) { if (t > maxDistance) break; continue; }
            if (isSolid(x, y, z)) {
                if (inBounds(prevX, prevY, prevZ) && !isSolid(prevX, prevY, prevZ)) {
                    return Optional.of(new Vector3i(prevX, prevY, prevZ));
                }
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /**
     * Coloca um bloco sólido nas coordenadas indicadas se a célula estiver livre e dentro dos limites,
     * garantindo que não substitui blocos sólidos já existentes.
     */
    public boolean placeAt(int x, int y, int z, byte blockId) {
        if (!inBounds(x, y, z) || isSolid(x, y, z)) return false;
        setBlock(x, y, z, blockId);
        return true;
    }

    private boolean isSolid(int x, int y, int z) {
        if (!inBounds(x,y,z)) return false;
        return palette.get(getBlock(x, y, z)).isSolid();
    }

    private boolean inBounds(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sizeX && y < sizeY && z < sizeZ;
    }

    public void setLit(boolean lit) {
        if (this.lit == lit) return;
        this.lit = lit;
        for (var e : geoms.entrySet()) {
            Geometry g = e.getValue();
            var oldMat = g.getMaterial();
            com.jme3.texture.Texture tex = oldMat.getTextureParam("DiffuseMap") != null
                    ? oldMat.getTextureParam("DiffuseMap").getTextureValue()
                    : (oldMat.getTextureParam("ColorMap") != null ? oldMat.getTextureParam("ColorMap").getTextureValue() : null);
            Material newMat;
            if (this.lit) {
                newMat = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
                if (tex != null) newMat.setTexture("DiffuseMap", tex);
                newMat.setBoolean("UseMaterialColors", true);
                newMat.setColor("Diffuse", ColorRGBA.White);
                newMat.setColor("Specular", ColorRGBA.White.mult(0.08f));
                newMat.setFloat("Shininess", 16f);
            } else {
                newMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
                if (tex != null) newMat.setTexture("ColorMap", tex);
            }
            applyRenderFlags(newMat);
            g.setMaterial(newMat);
        }
    }

    public void setWireframe(boolean wireframe) {
        if (this.wireframe == wireframe) return;
        this.wireframe = wireframe;

        for (Geometry g : geoms.values()) applyRenderFlags(g.getMaterial());
    }

    public void setCulling(boolean culling) {
        if (this.culling == culling) return;
        this.culling = culling;
        for (Geometry g : geoms.values()) applyRenderFlags(g.getMaterial());
    }

    public boolean isLit() { return lit; }
    public boolean isWireframe() { return wireframe; }
    public boolean isCulling() { return culling; }

    public void toggleRenderDebug() {
        System.out.println("Toggled render debug");
        setLit(!isLit());
        setWireframe(!isWireframe());
        setCulling(!isCulling());
    }

    public VoxelPalette getPalette() {
        return palette;
    }

    /**
     * Rebuilds meshes only for dirty chunks. Call this once per frame in your update loop.
     */
    public void rebuildDirtyChunks(PhysicsSpace physicsSpace) {
        int rebuilt = 0;
        for (int cx = 0; cx < chunkCountX; cx++) {
            for (int cy = 0; cy < chunkCountY; cy++) {
                for (int cz = 0; cz < chunkCountZ; cz++) {
                    Chunk chunk = chunks[cx][cy][cz];
                    if (chunk.isDirty()) {
                        // System.out.println("Rebuilding chunk: " + cx + "," + cy + "," + cz);
                        chunk.buildMesh(assetManager, palette);
                        chunk.updatePhysics(physicsSpace);
                        chunk.clearDirty();
                        rebuilt++;
                    }
                }
            }
        }
        if (rebuilt > 0) // System.out.println("Chunks rebuilt this frame: " + rebuilt);
        if (rebuilt > 0 && physicsSpace != null) {
            physicsSpace.update(0); // Force physics space to process changes
            // System.out.println("Physics space forced update after chunk physics changes.");
        }
    }

    /**
     * Clears the dirty flag on all chunks. Call after initial buildMeshes().
     */
    public void clearAllDirtyFlags() {
        for (int cx = 0; cx < chunkCountX; cx++)
            for (int cy = 0; cy < chunkCountY; cy++)
                for (int cz = 0; cz < chunkCountZ; cz++)
                    chunks[cx][cy][cz].clearDirty();
    }

    // simple int3
    public static class Vector3i {
        public final int x, y, z;
        public Vector3i(int x, int y, int z) { this.x=x; this.y=y; this.z=z; }

        public Vector3i(Vector3f vec3f) {
            this.x = (int) vec3f.x;
            this.y = (int) vec3f.y;
            this.z = (int) vec3f.z;
        }
    }
}
