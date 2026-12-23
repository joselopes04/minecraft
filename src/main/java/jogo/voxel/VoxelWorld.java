package jogo.voxel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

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

import jogo.config.WorldConfig;
import jogo.interaction.BlockPos;
import jogo.inventory.Container;
import jogo.inventory.ContainerKind;
import jogo.inventory.FurnaceContainer;
import jogo.util.ProcTextures;
import jogo.voxel.terrain.TerrainGenerator;

/**
 * O mundo voxel: infinito em X/Z, carregado em colunas de chunks à volta do jogador.
 * Lê e altera blocos, guarda os contentores (baús, fornalhas), aplica a gravidade,
 * faz raycasts a partir da câmara e reconstrói as malhas das chunks alteradas.
 */
public class VoxelWorld {
    private final AssetManager assetManager;
    private final int sizeY;
    private final VoxelPalette palette;

    private final Node node = new Node("VoxelWorld");
    private final Map<Byte, Geometry> geoms = new HashMap<>();
    private final Map<Byte, Material> materials = new HashMap<>();

    // Mapa de metadados dinâmicos: associa coordenadas de blocos (BlockPos) aos seus inventários (Container).
    // Permite que os blocos voxel (que internamente são apenas bytes de ID) possuam estado e inventário.
    // É global (não depende das colunas), por isso os itens de um baú sobrevivem ao descarregar a coluna.
    private final Map<BlockPos, Container> containers = new HashMap<>();

    private boolean lit = true;       // Shading: On by default
    private boolean wireframe = false; // Wireframe: Off by default
    private boolean culling = true;   // Culling: On by default

    //Criar o objeto TerrainGenerator com uma seed fixa para gerar o terreno
    private final TerrainGenerator terrainGenerator;

    // Mundo infinito em X/Z: colunas de chunks carregadas à volta do jogador
    private final int chunkSize = Chunk.SIZE;
    private final int chunkCountY;
    private final Map<ChunkPos, ChunkColumn> columns = new HashMap<>();
    // Colunas que o jogador alterou e que já foram descarregadas (ficam em memória para não perder alterações)
    private final Map<ChunkPos, ChunkColumn> savedColumns = new HashMap<>();

    // Filas de carregamento (recalculadas quando o jogador muda de coluna)
    private ChunkPos lastPlayerColumn = null;
    private final ArrayDeque<ChunkPos> toGenerate = new ArrayDeque<>();
    private final List<ChunkPos> toMesh = new ArrayList<>();

    /**
     * Cria um mundo vazio (as colunas são geradas por {@link #loadAround} e {@link #update}).
     *
     * @param assetManager para carregar texturas e materiais
     * @param sizeY altura do mundo, em blocos
     * @param terrainGenerator gerador do terreno das colunas novas
     */
    public VoxelWorld(AssetManager assetManager, int sizeY, TerrainGenerator terrainGenerator) {
        this.assetManager = assetManager;
        this.sizeY = sizeY;
        this.palette = VoxelPalette.defaultPalette();
        this.terrainGenerator = terrainGenerator;
        this.chunkCountY = (int) Math.ceil(sizeY / (float) chunkSize);
        initMaterials();
    }

    // ---------- Acesso a colunas / chunks ----------

    private ChunkColumn getColumn(int x, int z) {
        return columns.get(new ChunkPos(Math.floorDiv(x, chunkSize), Math.floorDiv(z, chunkSize)));
    }

    /**
     * Indica se a coluna que contém a posição (x, z) já está carregada em memória.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @return {@code true} se a coluna existe; {@code false} se ainda não foi gerada/carregada
     */
    public boolean isColumnLoaded(int x, int z) {
        return getColumn(x, z) != null;
    }

    // Helper to get chunk and local coordinates (floorDiv/floorMod: funcionam com coordenadas negativas)
    private Chunk getChunk(int x, int y, int z) {
        if (y < 0 || y >= sizeY) return null;
        ChunkColumn col = getColumn(x, z);
        return col == null ? null : col.getChunk(Math.floorDiv(y, chunkSize));
    }
    private int lx(int x) { return Math.floorMod(x, chunkSize); }
    private int ly(int y) { return Math.floorMod(y, chunkSize); }
    private int lz(int z) { return Math.floorMod(z, chunkSize); }

    /**
     * Lê o id do bloco numa posição do mundo.
     * Devolve AIR fora da altura do mundo ou em colunas que ainda não estão carregadas.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @return o id do bloco, ou AIR_ID
     */
    public byte getBlock(int x, int y, int z) {
        Chunk c = getChunk(x, y, z);
        if (c == null) return VoxelPalette.AIR_ID;
        return c.get(lx(x), ly(y), lz(z));
    }

    /**
     * Muda um bloco e marca a sua chunk (e as vizinhas, se estiver numa aresta) para reconstruir.
     * A coluna passa a ser guardada. Fora do mundo carregado não faz nada.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @param id novo id do bloco
     */
    public void setBlock(int x, int y, int z, byte id) {
        Chunk c = getChunk(x, y, z);
        if (c != null) {
            c.set(lx(x), ly(y), lz(z), id);
            c.markDirty();
            getColumn(x, z).markModified(); // a coluna passa a ser guardada quando for descarregada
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

    // ---------- Streaming de colunas ----------

    private ChunkPos columnOf(Vector3f p) {
        return new ChunkPos(Math.floorDiv((int) Math.floor(p.x), chunkSize),
                            Math.floorDiv((int) Math.floor(p.z), chunkSize));
    }

    /**
     * Carrega já, sem limite por frame, as colunas num raio à volta de pos.
     * Usado no arranque e no respawn, para o jogador não cair no vazio.
     *
     * @param pos posição à volta da qual carregar
     * @param radius raio em colunas
     * @param space espaço físico para as chunks (pode ser null)
     */
    public void loadAround(Vector3f pos, int radius, PhysicsSpace space) {
        ChunkPos center = columnOf(pos);
        for (int dx = -radius - 1; dx <= radius + 1; dx++)
            for (int dz = -radius - 1; dz <= radius + 1; dz++)
                ensureGenerated(new ChunkPos(center.x() + dx, center.z() + dz));
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++)
                meshColumn(columns.get(new ChunkPos(center.x() + dx, center.z() + dz)), space);
    }

    /**
     * Chamar uma vez por frame: carrega as colunas que faltam perto do jogador
     * (no máximo COLUMNS_PER_FRAME de cada tipo) e descarrega as que ficaram longe.
     *
     * @param playerPos posição atual do jogador
     * @param space espaço físico para as chunks (pode ser null)
     */
    public void update(Vector3f playerPos, PhysicsSpace space) {
        ChunkPos center = columnOf(playerPos);
        int r = WorldConfig.World.RENDER_DISTANCE;
        if (!center.equals(lastPlayerColumn)) {
            lastPlayerColumn = center;
            unloadFarColumns(center, r + 2, space);
            refreshQueues(center, r);
        }

        // 1. Dados dos blocos (raio R+1)
        int budget = WorldConfig.World.COLUMNS_PER_FRAME;
        while (budget > 0 && !toGenerate.isEmpty()) {
            ChunkPos p = toGenerate.poll();
            if (!columns.containsKey(p)) {
                ensureGenerated(p);
                budget--;
            }
        }

        // 2. Malha + física (raio R), só quando as 4 vizinhas já têm dados
        budget = WorldConfig.World.COLUMNS_PER_FRAME;
        Iterator<ChunkPos> it = toMesh.iterator();
        while (budget > 0 && it.hasNext()) {
            ChunkPos p = it.next();
            ChunkColumn col = columns.get(p);
            if (col == null || !neighborsGenerated(p)) continue; // ainda à espera de dados
            if (!col.isMeshed()) {
                meshColumn(col, space);
                budget--;
            }
            it.remove();
        }
    }

    /** Recalcula as filas, ordenadas da coluna mais perto para a mais longe. */
    private void refreshQueues(ChunkPos center, int r) {
        List<ChunkPos> gen = new ArrayList<>();
        toMesh.clear();
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                ChunkPos p = new ChunkPos(center.x() + dx, center.z() + dz);
                if (!columns.containsKey(p)) gen.add(p);
                if (Math.abs(dx) <= r && Math.abs(dz) <= r) {
                    ChunkColumn col = columns.get(p);
                    if (col == null || !col.isMeshed()) toMesh.add(p);
                }
            }
        }
        Comparator<ChunkPos> byDistance = Comparator.comparingInt(p -> p.distSq(center));
        gen.sort(byDistance);
        toMesh.sort(byDistance);
        toGenerate.clear();
        toGenerate.addAll(gen);
    }

    private void unloadFarColumns(ChunkPos center, int maxDist, PhysicsSpace space) {
        Iterator<Map.Entry<ChunkPos, ChunkColumn>> it = columns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ChunkPos, ChunkColumn> e = it.next();
            if (e.getKey().chebyshevDistance(center) > maxDist) {
                ChunkColumn col = e.getValue();
                col.unload(space);
                if (col.isModified()) savedColumns.put(e.getKey(), col); // não perder blocos alterados
                it.remove();
            }
        }
    }

    /** Devolve a coluna carregada; se não existir, recupera-a das guardadas ou gera-a. */
    private ChunkColumn ensureGenerated(ChunkPos pos) {
        ChunkColumn col = columns.get(pos);
        if (col != null) return col;
        col = savedColumns.remove(pos);
        if (col == null) {
            col = new ChunkColumn(pos, chunkCountY);
            col.generate(terrainGenerator, sizeY);
        }
        columns.put(pos, col);
        return col;
    }

    private boolean neighborsGenerated(ChunkPos p) {
        return columns.containsKey(new ChunkPos(p.x() + 1, p.z()))
            && columns.containsKey(new ChunkPos(p.x() - 1, p.z()))
            && columns.containsKey(new ChunkPos(p.x(), p.z() + 1))
            && columns.containsKey(new ChunkPos(p.x(), p.z() - 1));
    }

    private void meshColumn(ChunkColumn col, PhysicsSpace space) {
        if (col == null || col.isMeshed()) return;
        node.attachChild(col.getNode()); // ligar à cena antes de criar a física
        for (Chunk chunk : col.getChunks()) {
            chunk.buildMesh(assetManager, palette, this);
            chunk.updatePhysics(space);
            chunk.clearDirty();
        }
        col.setMeshed(true);
    }

    // ---------- Blocos, contentores e gravidade ----------

    /**
     * Parte o bloco (fica ar) e apaga o contentor dessa posição.
     * Não parte blocos inquebráveis nem contentores com itens dentro.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @return true se o bloco foi partido
     */
    public boolean breakAt(int x, int y, int z) {
        if (!inBounds(x,y,z)) return false;
        if (!getBlockType(x, y, z).isBreakable()) return false; // ex. bedrock
        BlockPos pos = new BlockPos(x, y, z);
        Container container = getContainer(pos);
        if (container != null && !container.isEmpty()) return false; // com itens dentro não se parte
        setBlock(x, y, z, VoxelPalette.AIR_ID);
        // Quando um bloco é destruído, liberta o contentor/inventário associado a essa posição
        removeContainer(pos);
        return true;
    }

    /**
     * Remove um bloco líquido (usado pelo balde).
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @return true se removeu; false se a posição não for líquido
     */
    public boolean takeLiquidAt(int x, int y, int z) {
        if (!inBounds(x, y, z)) return false;
        if (!getBlockType(x, y, z).isLiquid()) return false;
        setBlock(x, y, z, VoxelPalette.AIR_ID);
        return true;
    }

    /**
     * Obtém o contentor associado à posição ou cria um novo com o título e tamanho indicados.
     *
     * @param pos posição do bloco
     * @param kind tipo de contentor
     * @param title título mostrado na interface
     * @param slots número de espaços
     * @return o contentor existente ou o novo
     */
    public Container getOrCreateContainer(BlockPos pos, ContainerKind kind, String title, int slots) {
        return getOrCreateContainer(pos, () -> new Container(kind, title, slots));
    }

    /**
     * Igual, para blocos com um tipo de contentor próprio (ex. fornalha).
     *
     * @param pos posição do bloco
     * @param factory cria o contentor se ainda não existir
     * @return o contentor existente ou o novo
     */
    public Container getOrCreateContainer(BlockPos pos, Supplier<Container> factory) {
        return containers.computeIfAbsent(pos, p -> factory.get());
    }

    /**
     * Obtém o contentor existente numa posição específica.
     *
     * @param pos posição do bloco
     * @return o contentor, ou null se não existir
     */
    public Container getContainer(BlockPos pos) {
        return containers.get(pos);
    }

    /**
     * Remove o contentor associado à posição (neste caso, quando o mesmo é destruído).
     *
     * @param pos posição do bloco
     */
    public void removeContainer(BlockPos pos) {
        containers.remove(pos);
    }

    /**
     * Devolve os contentores do mundo, indexados pela posição do bloco.
     *
     * @return vista só de leitura; para alterar use {@link #getOrCreateContainer} ou {@link #removeContainer}
     */
    public Map<BlockPos, Container> getContainers() {
        return Collections.unmodifiableMap(containers);
    }

    /**
     * Repõe os inventários guardados.
     *
     * @param data contentores lidos do save, por posição
     */
    public void importContainers(Map<BlockPos, Container> data) {
        containers.putAll(data);
    }

    /**
     * Faz trabalhar as fornalhas das colunas carregadas (as outras ficam em pausa) e troca
     * o bloco entre aceso e apagado quando o estado muda.
     *
     * @param tpf tempo desde o último frame, em segundos
     * @return true se algum bloco mudou (é preciso reconstruir chunks/física).
     */
    public boolean updateFurnaces(float tpf) {
        boolean changed = false;
        for (Map.Entry<BlockPos, Container> e : containers.entrySet()) {
            if (!(e.getValue() instanceof FurnaceContainer furnace)) continue;
            BlockPos pos = e.getKey();
            if (!inBounds(pos.x(), pos.y(), pos.z())) continue;

            furnace.tick(tpf);
            byte wanted = furnace.isLit() ? VoxelPalette.FURNACE_LIT_ID : VoxelPalette.FURNACE_ID;
            if (getBlock(pos.x(), pos.y(), pos.z()) != wanted) {
                setBlock(pos.x(), pos.y(), pos.z(), wanted);
                changed = true;
            }
        }
        return changed;
    }

    // ---------- Gravar / carregar ----------

    /**
     * Blocos de todas as colunas que o jogador alterou (carregadas ou já descarregadas).
     * As outras não precisam de ser guardadas: voltam a ser geradas iguais pela seed.
     *
     * @return os blocos de cada coluna alterada (ver {@link ChunkColumn#exportBlocks()})
     */
    public Map<ChunkPos, byte[]> exportModifiedColumns() {
        Map<ChunkPos, byte[]> out = new HashMap<>();
        for (ChunkColumn col : savedColumns.values()) out.put(col.getPos(), col.exportBlocks());
        for (ChunkColumn col : columns.values()) {
            if (col.isModified()) out.put(col.getPos(), col.exportBlocks());
        }
        return out;
    }

    /**
     * Repõe as colunas guardadas. Ficam em savedColumns, por isso são usadas em vez do
     * gerador quando o jogador se aproximar (ver ensureGenerated).
     * Colunas com outro tamanho (a altura do mundo mudou) são ignoradas.
     *
     * @param data blocos de cada coluna, lidos do save
     */
    public void importColumns(Map<ChunkPos, byte[]> data) {
        int expected = chunkCountY * chunkSize * chunkSize * chunkSize;
        for (Map.Entry<ChunkPos, byte[]> e : data.entrySet()) {
            if (e.getValue().length != expected) continue; // altura do mundo mudou: gera-se de novo
            ChunkColumn col = new ChunkColumn(e.getKey(), chunkCountY);
            col.importBlocks(e.getValue());
            savedColumns.put(e.getKey(), col);
        }
    }

    /**
     * Retorna o VoxelBlockType presente nas coordenadas inteiras fornecidas,
     * convertendo o ID do bloco através da paleta do mundo.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @return o tipo do bloco (ar fora do mundo carregado)
     */
    public VoxelBlockType getBlockType(int x, int y, int z) {
        return palette.get(getBlock(x, y, z));
    }

    /**
     * A célula está dentro do mundo carregado e não é sólida (ar ou água)?
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @return true se um bloco com gravidade pode cair para lá
     */
    public boolean canFallInto(int x, int y, int z) {
        if (!inBounds(x, y, z)) return false; // protege contra y = -1 e colunas por carregar
        return !palette.get(getBlock(x, y, z)).isSolid();
    }

    /**
     * Faz cair instantaneamente o bloco com gravidade em (x,y,z) e toda a
     * coluna de blocos com gravidade que estiver por cima dele.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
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

    /**
     * Devolve o nó da cena com todas as colunas carregadas.
     *
     * @return o nó do mundo
     */
    public Node getNode() { return node; }

    /**
     * Procura o bloco sólido mais alto de uma coluna de blocos.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @return a coordenada Y, ou -1 se não houver blocos sólidos (ou a coluna não estiver carregada)
     */
    public int getTopSolidY(int x, int z) {
        for (int y = sizeY - 1; y >= 0; y--) {
            if (palette.get(getBlock(x, y, z)).isSolid()) return y;
        }
        return -1;
    }

    /**
     * Spawn no centro da coluna (0,0). Chamar depois de loadAround para o terreno já existir.
     *
     * @return posição 3 blocos acima do chão (ou SPAWN_LEVEL se não houver chão)
     */
    public Vector3f getRecommendedSpawn() {
        int cx = chunkSize / 2;
        int cz = chunkSize / 2;
        int ty = getTopSolidY(cx, cz);
        if (ty < 0) ty = WorldConfig.World.SPAWN_LEVEL;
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

    /**
     * Procura o primeiro bloco sólido ao longo da linha de visão da câmara.
     *
     * @param cam câmara do jogador
     * @param maxDistance alcance máximo, em blocos
     * @return a posição do bloco, ou vazio se não houver nenhum ao alcance
     */
    public Optional<BlockPos> pickFirstSolid(Camera cam, float maxDistance) {
        return raycastSolid(cam, maxDistance).map(RayHit::solid);
    }

    // Bloco sólido atingido e a célula atravessada antes dele (previous = null se a câmara começa dentro do bloco)
    private record RayHit(BlockPos solid, BlockPos previous) {}

    // Travessia DDA da grelha ao longo da linha de visão, partilhada por pickFirstSolid e pickPlaceTarget
    private Optional<RayHit> raycastSolid(Camera cam, float maxDistance) {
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
        if (inBounds(x,y,z) && isSolid(x,y,z)) return Optional.of(new RayHit(new BlockPos(x,y,z), null));

        while (t <= maxDistance) {
            BlockPos prev = new BlockPos(x, y, z);
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) { x += stepX; t = tMaxX; tMaxX += tDeltaX; }
                else { z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; }
            } else {
                if (tMaxY < tMaxZ) { y += stepY; t = tMaxY; tMaxY += tDeltaY; }
                else { z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; }
            }
            if (!inBounds(x,y,z)) { if (t > maxDistance) break; continue; }
            if (isSolid(x,y,z)) return Optional.of(new RayHit(new BlockPos(x,y,z), prev));
        }
        return Optional.empty();
    }

    /**
     * Procura o primeiro bloco líquido (ex.: água ou lava) ao longo da linha de visão da câmara.
     * Se encontrar um bloco sólido antes do líquido, devolve Optional.empty().
     *
     * @param cam câmara do jogador
     * @param maxDistance alcance máximo, em blocos
     * @return a posição do líquido, ou vazio
     */
    public Optional<BlockPos> pickFirstLiquid(Camera cam, float maxDistance) {
        Vector3f origin = cam.getLocation();
        Vector3f dir = cam.getDirection().normalize();

        float step = 0.05f;
        for (float t = 0f; t <= maxDistance; t += step) {
            int x = (int) Math.floor(origin.x + dir.x * t);
            int y = (int) Math.floor(origin.y + dir.y * t);
            int z = (int) Math.floor(origin.z + dir.z * t);

            if (!inBounds(x, y, z)) continue;
            VoxelBlockType type = getBlockType(x, y, z);
            if (type.isLiquid()) {
                return Optional.of(new BlockPos(x, y, z));
            }
            if (type.isSolid()) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /**
     * Determina a célula de ar imediatamente adjacente à face do bloco sólido que o jogador está a olhar,
     * para permitir colocar um novo bloco nessa posição.
     * Usa a travessia de {@link #raycastSolid(Camera, float)}: é a célula atravessada antes do bloco sólido
     * (nunca é sólida, porque a travessia só continua por células vazias ou fora dos limites).
     *
     * @param cam câmara do jogador
     * @param maxDistance alcance máximo, em blocos
     * @return a célula onde colocar o bloco, ou vazio
     */
    public Optional<BlockPos> pickPlaceTarget(Camera cam, float maxDistance) {
        return raycastSolid(cam, maxDistance).map(RayHit::previous).filter(p -> inBounds(p.x(), p.y(), p.z()));
    }

    /**
     * Coloca um bloco sólido nas coordenadas indicadas se a célula estiver livre e dentro dos limites,
     * garantindo que não substitui blocos sólidos já existentes.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @param blockId id do bloco a colocar
     * @return true se o bloco foi colocado
     */
    public boolean placeAt(int x, int y, int z, byte blockId) {
        if (!inBounds(x, y, z) || isSolid(x, y, z)) return false;
        setBlock(x, y, z, blockId);
        return true;
    }

    /**
     * Diz se o bloco na posição dada é sólido.
     *
     * @param x coordenada X do mundo (em blocos)
     * @param y coordenada Y do mundo (em blocos)
     * @param z coordenada Z do mundo (em blocos)
     * @return {@code true} se for sólido; {@code false} se não for, se estiver fora dos limites
     *         ou numa coluna por carregar
     */
    public boolean isSolid(int x, int y, int z) {
        if (!inBounds(x,y,z)) return false;
        return palette.get(getBlock(x, y, z)).isSolid();
    }

    /** Dentro da altura do mundo e numa coluna carregada. */
    private boolean inBounds(int x, int y, int z) {
        return y >= 0 && y < sizeY && getColumn(x, z) != null;
    }

    /**
     * Liga ou desliga a iluminação (material Lighting ou Unshaded) das geometrias de debug.
     *
     * @param lit true para usar iluminação
     */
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

    /**
     * Liga ou desliga o modo wireframe (só as arestas dos triângulos).
     *
     * @param wireframe true para desenhar em wireframe
     */
    public void setWireframe(boolean wireframe) {
        if (this.wireframe == wireframe) return;
        this.wireframe = wireframe;

        for (Geometry g : geoms.values()) applyRenderFlags(g.getMaterial());
    }

    /**
     * Liga ou desliga o back-face culling (não desenhar as faces de trás).
     *
     * @param culling true para ligar o culling
     */
    public void setCulling(boolean culling) {
        if (this.culling == culling) return;
        this.culling = culling;
        for (Geometry g : geoms.values()) applyRenderFlags(g.getMaterial());
    }

    /**
     * Diz se a iluminação está ligada.
     *
     * @return true se ligada
     */
    public boolean isLit() { return lit; }

    /**
     * Diz se o modo wireframe está ligado.
     *
     * @return true se ligado
     */
    public boolean isWireframe() { return wireframe; }

    /**
     * Diz se o back-face culling está ligado.
     *
     * @return true se ligado
     */
    public boolean isCulling() { return culling; }

    /** Troca os três modos de debug (iluminação, wireframe e culling) de uma vez. */
    public void toggleRenderDebug() {
        System.out.println("Toggled render debug");
        setLit(!isLit());
        setWireframe(!isWireframe());
        setCulling(!isCulling());
    }

    /**
     * Devolve a paleta de tipos de bloco do mundo.
     *
     * @return a paleta
     */
    public VoxelPalette getPalette() {
        return palette;
    }

    /**
     * Reconstrói a malha e a física só das chunks dirty das colunas que estão na cena.
     *
     * @param physicsSpace espaço físico (pode ser null)
     */
    public void rebuildDirtyChunks(PhysicsSpace physicsSpace) {
        int rebuilt = 0;
        for (ChunkColumn col : columns.values()) {
            if (!col.isMeshed()) continue;
            for (Chunk chunk : col.getChunks()) {
                if (chunk.isDirty()) {
                    chunk.buildMesh(assetManager, palette, this);
                    chunk.updatePhysics(physicsSpace);
                    chunk.clearDirty();
                    rebuilt++;
                }
            }
        }
        if (rebuilt > 0 && physicsSpace != null) {
            physicsSpace.update(0); // Force physics space to process changes
        }
    }
}
