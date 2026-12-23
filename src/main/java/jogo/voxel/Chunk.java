package jogo.voxel;

import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.MeshCollisionShape; // ALTERADO: forma de malha do Bullet, com filtro de arestas (substitui CollisionShape + CollisionShapeFactory)
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.material.Material;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import jogo.voxel.blocks.LiquidBlockType;

import java.util.ArrayList; // ADICIONADO: lista para juntar as malhas da chunk
import java.util.IdentityHashMap;
import java.util.List; // ADICIONADO: tipo da lista
import java.util.Map;

/**
 * Um bloco cúbico do mundo voxel com SIZE×SIZE×SIZE blocos. Guarda os ids dos blocos,
 * constrói a malha visual (sólidos e líquidos em nós separados) e o corpo físico.
 */
public class Chunk {
    /** Lado da chunk, em blocos. */
    public static final int SIZE = 16;
    private final int chunkX, chunkY, chunkZ;
    private final byte[][][] vox;
    private final Node node;
    private final Node solidNode = new Node("Solids");
    private final Node liquidNode = new Node("Liquids");

    private boolean dirty = true;

    private RigidBodyControl rigidBody;

    /**
     * Cria uma chunk vazia (só ar).
     *
     * @param chunkX coordenada X da chunk (em chunks)
     * @param chunkY coordenada Y da chunk (em chunks)
     * @param chunkZ coordenada Z da chunk (em chunks)
     */
    public Chunk(int chunkX, int chunkY, int chunkZ) {
        this.chunkX = chunkX;
        this.chunkY = chunkY;
        this.chunkZ = chunkZ;
        this.vox = new byte[SIZE][SIZE][SIZE];
        this.node = new Node("Chunk_" + chunkX + "," + chunkY + "," + chunkZ);
        node.attachChild(solidNode);
        node.attachChild(liquidNode);
    }

    /**
     * Devolve o nó da cena com as malhas desta chunk.
     *
     * @return o nó da chunk
     */
    public Node getNode() { return node; }

    /**
     * Lê o id de um bloco.
     *
     * @param x coordenada local X (0 a SIZE-1)
     * @param y coordenada local Y (0 a SIZE-1)
     * @param z coordenada local Z (0 a SIZE-1)
     * @return o id do bloco (ver {@link VoxelPalette})
     */
    public byte get(int x, int y, int z) { return vox[x][y][z]; }

    /**
     * Muda o id de um bloco (não marca a chunk como dirty).
     *
     * @param x coordenada local X (0 a SIZE-1)
     * @param y coordenada local Y (0 a SIZE-1)
     * @param z coordenada local Z (0 a SIZE-1)
     * @param id novo id do bloco
     */
    public void set(int x, int y, int z, byte id) { vox[x][y][z] = id; }

    /**
     * Devolve a coordenada X da chunk.
     *
     * @return X em chunks
     */
    public int getChunkX() { return chunkX; }

    /**
     * Devolve a coordenada Y da chunk.
     *
     * @return Y em chunks
     */
    public int getChunkY() { return chunkY; }

    /**
     * Devolve a coordenada Z da chunk.
     *
     * @return Z em chunks
     */
    public int getChunkZ() { return chunkZ; }

    /** Marca a chunk para reconstruir a malha. */
    public void markDirty() { dirty = true; }

    /**
     * Diz se a malha tem de ser reconstruída.
     *
     * @return true se a chunk mudou desde a última malha
     */
    public boolean isDirty() { return dirty; }

    /** Indica que a malha já está atualizada. */
    public void clearDirty() { dirty = false; }

    /** Todas as faces de uma chunk que partilham o mesmo Material vão para a mesma malha. */
    private static final class Batch {
        final VoxelBlockType type;
        final Material material;
        final MeshBuilder builder = new MeshBuilder();
        Batch(VoxelBlockType type, Material material) {
            this.type = type;
            this.material = material;
        }
    }

    /**
     * Constrói as malhas desta chunk (só as faces visíveis) e põe-nas no nó.
     *
     * @param assetManager para carregar os materiais
     * @param palette tipos de bloco por id
     * @param world mundo, para ver os blocos vizinhos noutras chunks
     */
    public void buildMesh(AssetManager assetManager, VoxelPalette palette, VoxelWorld world) {
        solidNode.detachAllChildren();
        liquidNode.detachAllChildren();
        // IdentityHashMap: os materiais estão em cache (VoxelBlockType), por isso a identidade basta
        Map<Material, Batch> batches = new IdentityHashMap<>();

        int baseX = chunkX * SIZE, baseY = chunkY * SIZE, baseZ = chunkZ * SIZE;
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    byte id = vox[x][y][z];
                    if (id == VoxelPalette.AIR_ID) continue;

                    VoxelBlockType type = palette.get(id);
                    boolean isLiquid = type instanceof LiquidBlockType;
                    if (!type.isSolid() && !isLiquid) continue;

                    int wx = baseX + x, wy = baseY + y, wz = baseZ + z;

                    float inset = type.getSideInset();
                    boolean forceSides = inset > 0f; // lados recuados veem-se sempre, mesmo com um bloco encostado

                    // Só adiciona a face se o vizinho (mesmo noutra chunk) não a esconder
                    if (forceSides || !shouldHideFace(world, palette, wx + 1, wy, wz, id, isLiquid)) addFace(batches, assetManager, type, MeshBuilder.Face.PX, wx, wy, wz, inset);
                    if (forceSides || !shouldHideFace(world, palette, wx - 1, wy, wz, id, isLiquid)) addFace(batches, assetManager, type, MeshBuilder.Face.NX, wx, wy, wz, inset);
                    if (!shouldHideFace(world, palette, wx, wy + 1, wz, id, isLiquid)) addFace(batches, assetManager, type, MeshBuilder.Face.PY, wx, wy, wz, inset);
                    if (!shouldHideFace(world, palette, wx, wy - 1, wz, id, isLiquid)) addFace(batches, assetManager, type, MeshBuilder.Face.NY, wx, wy, wz, inset);
                    if (forceSides || !shouldHideFace(world, palette, wx, wy, wz + 1, id, isLiquid)) addFace(batches, assetManager, type, MeshBuilder.Face.PZ, wx, wy, wz, inset);
                    if (forceSides || !shouldHideFace(world, palette, wx, wy, wz - 1, id, isLiquid)) addFace(batches, assetManager, type, MeshBuilder.Face.NZ, wx, wy, wz, inset);
                }
            }
        }

        for (Batch b : batches.values()) {
            if (b.builder.isEmpty()) continue;
            Geometry g = new Geometry("chunk_" + chunkX + "_" + chunkY + "_" + chunkZ + "_" + b.type.getName(),
                    b.builder.build());
            g.setMaterial(b.material);
            if (b.type instanceof LiquidBlockType liquid) {
                if (liquid.isTransparent()) g.setQueueBucket(RenderQueue.Bucket.Transparent);
                liquidNode.attachChild(g);
            } else {
                solidNode.attachChild(g);
            }
        }
    }

    private void addFace(Map<Material, Batch> batches, AssetManager assetManager, VoxelBlockType type,
                         MeshBuilder.Face face, int wx, int wy, int wz, float inset) {
        Material mat = type.getMaterial(assetManager, face);
        batches.computeIfAbsent(mat, m -> new Batch(type, m)).builder.addVoxelFace(wx, wy, wz, face, inset);
    }

    /**
     * Recria o corpo físico da chunk a partir das malhas sólidas. Chamar depois de buildMesh.
     *
     * @param space espaço físico (null = sem física, só malha visual)
     */
    public void updatePhysics(PhysicsSpace space) {
        removePhysics(space);
        if (space == null) {
            return; // sem física (testes / modo headless): só a malha visual
        }
        if (solidNode.getQuantity() > 0) {
            if (node.getParent() == null) {
                // System.out.println("Warning: Chunk node [" + chunkX + "," + chunkY + "," + chunkZ + "] not attached to world node before physics update!");
            }
            List<Mesh> meshes = new ArrayList<>(); // ADICIONADO: junta as malhas de todos os blocos sólidos da chunk
            for (int i = 0; i < solidNode.getQuantity(); i++) {
                if (solidNode.getChild(i) instanceof Geometry g) {
                    meshes.add(g.getMesh()); // ALTERADO: usa a malha diretamente em vez de clonar a geometria para um tempNode
                }
            }
            if (!meshes.isEmpty()) { // ALTERADO: verifica a lista em vez do tempNode
                MeshCollisionShape shape = new MeshCollisionShape(meshes.toArray(new Mesh[0])); // ALTERADO: UMA só malha de colisão por chunk (antes era uma por tipo de bloco/face)
                shape.setContactFilterEnabled(true); // ADICIONADO: liga o filtro de arestas internas do Bullet, que evita os "saltinhos" nas junções entre blocos
                rigidBody = new RigidBodyControl(shape, 0f);
                node.addControl(rigidBody);
                space.add(rigidBody);
                // System.out.println("Added new RigidBodyControl for chunk [" + chunkX + "," + chunkY + "," + chunkZ + "]");
            }
        }
    }

    /**
     * Remove o corpo físico desta chunk (se existir).
     * Usar o mesmo space com que a física foi criada; com null só limpa a chunk.
     *
     * @param space espaço físico onde o corpo foi adicionado (pode ser null)
     */
    public void removePhysics(PhysicsSpace space) {
        if (rigidBody != null) {
            if (space != null) {
                space.remove(rigidBody);
            }
            node.removeControl(rigidBody);
            rigidBody = null;
        }
    }

    /**
     * Liberta malhas e física ao descarregar; fica dirty para ser reconstruída se voltar a carregar.
     *
     * @param space espaço físico da chunk (pode ser null)
     */
    public void unload(PhysicsSpace space) {
        removePhysics(space);
        solidNode.detachAllChildren();
        liquidNode.detachAllChildren();
        dirty = true;
    }

    /**
     * A face fica escondida se o vizinho (mesmo noutra chunk) for sólido e opaco,
     * ou se for o mesmo líquido. Abaixo do mundo (y < 0) nunca se vê, por isso também se esconde.
     */
    private boolean shouldHideFace(VoxelWorld world, VoxelPalette palette, int wx, int wy, int wz,
                                   byte currentId, boolean currentIsLiquid) {
        if (wy < 0) return true; // fundo do mundo nunca é visível
        int lx = wx - chunkX * SIZE, ly = wy - chunkY * SIZE, lz = wz - chunkZ * SIZE;
        byte neighborId;
        if (lx >= 0 && ly >= 0 && lz >= 0 && lx < SIZE && ly < SIZE && lz < SIZE) {
            neighborId = vox[lx][ly][lz];            // vizinho dentro desta chunk (rápido)
        } else {
            neighborId = world.getBlock(wx, wy, wz); // vizinho noutra chunk (AIR fora do mundo)
        }
        if (neighborId == VoxelPalette.AIR_ID) return false;
        VoxelBlockType neighbor = palette.get(neighborId);
        if (neighbor.isSolid() && neighbor.isOpaque()) return true; // folhas/cacto não escondem faces vizinhas
        return currentIsLiquid && neighborId == currentId;
    }
}