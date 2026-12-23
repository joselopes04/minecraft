package jogo.voxel;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.scene.Node;

import jogo.voxel.terrain.Biome;
import jogo.voxel.terrain.TerrainGenerator;

/** Uma coluna vertical de chunks (toda a altura do mundo) na posição (cx, cz). */
public class ChunkColumn {
    private final ChunkPos pos;
    private final Chunk[] chunks;
    private final Node node;
    private boolean meshed = false;   // já tem malha e física na cena?
    private boolean modified = false; // o jogador alterou algum bloco? (se sim, guarda-se ao descarregar)

    /**
     * Cria uma coluna de chunks vazias.
     *
     * @param pos posição da coluna (em chunks)
     * @param chunkCountY número de chunks na vertical
     */
    public ChunkColumn(ChunkPos pos, int chunkCountY) {
        this.pos = pos;
        this.node = new Node("Column_" + pos.x() + "," + pos.z());
        this.chunks = new Chunk[chunkCountY];
        for (int cy = 0; cy < chunkCountY; cy++) {
            chunks[cy] = new Chunk(pos.x(), cy, pos.z());
            node.attachChild(chunks[cy].getNode());
        }
    }

    /**
     * Preenche os blocos da coluna com o terreno (igual ao antigo generateLayers, mas só 16×16 colunas).
     *
     * @param gen gerador de terreno
     * @param sizeY altura do mundo, em blocos
     */
    public void generate(TerrainGenerator gen, int sizeY) {
        int baseX = pos.x() * Chunk.SIZE, baseZ = pos.z() * Chunk.SIZE;
        for (int x = 0; x < Chunk.SIZE; x++) {
            for (int z = 0; z < Chunk.SIZE; z++) {
                int surfaceHeight = gen.generateTerrainHeight(baseX + x, baseZ + z);
                Biome biome = gen.getBiome(baseX + x, baseZ + z);
                TerrainGenerator.LavaLake lake = gen.getLavaLake(baseX + x, baseZ + z);
                int maxBlockY = Math.min(gen.getHighestBlockY(surfaceHeight), sizeY - 1);
                for (int y = 0; y <= maxBlockY; y++) {
                    byte blockId = gen.chooseBlockId(baseX + x, y, baseZ + z, surfaceHeight, biome);
                    if (lake != null && y > lake.bottom()) {
                        if (y <= lake.level()) blockId = VoxelPalette.LAVA_ID;               // Enche a bacia de lava
                        else if (y <= surfaceHeight) blockId = VoxelPalette.AIR_ID;          // Escava o terreno acima da lava
                    }
                    if (blockId != VoxelPalette.AIR_ID) {
                        chunks[y / Chunk.SIZE].set(x, y % Chunk.SIZE, z, blockId);
                    }
                }
            }
        }

        // Árvores: o gerador desenha árvores inteiras (também as das colunas vizinhas que
        // chegam aqui) e só se guardam os blocos que caem dentro desta coluna.
        gen.generateTrees(baseX, baseZ, Chunk.SIZE, (wx, y, wz, id, overwriteLeaves) -> {
            int lx = wx - baseX, lz = wz - baseZ;
            if (lx < 0 || lx >= Chunk.SIZE || lz < 0 || lz >= Chunk.SIZE || y < 0 || y >= sizeY) return;
            Chunk c = chunks[y / Chunk.SIZE];
            int ly = y % Chunk.SIZE;
            byte cur = c.get(lx, ly, lz);
            if (cur == VoxelPalette.AIR_ID || (overwriteLeaves && isLeaves(cur))) {
                c.set(lx, ly, lz, id);
            }
        });
    }

    private static boolean isLeaves(byte id) {
        int i = Byte.toUnsignedInt(id);
        return i >= VoxelPalette.LEAVES_START && i <= VoxelPalette.LEAVES_END;
    }

    /**
     * Copia todos os blocos da coluna para um array (para gravar).
     *
     * @return os ids dos blocos, chunk a chunk, por ordem x, y, z
     */
    public byte[] exportBlocks() {
        int n = Chunk.SIZE;
        byte[] data = new byte[chunks.length * n * n * n];
        int i = 0;
        for (Chunk c : chunks)
            for (int x = 0; x < n; x++)
                for (int y = 0; y < n; y++)
                    for (int z = 0; z < n; z++)
                        data[i++] = c.get(x, y, z);
        return data;
    }

    /**
     * Põe na coluna os blocos guardados (em vez de generate). Fica marcada como alterada.
     *
     * @param data ids dos blocos, no formato de {@link #exportBlocks()}
     * @throws ArrayIndexOutOfBoundsException se data for mais pequeno que a coluna
     */
    public void importBlocks(byte[] data) {
        int n = Chunk.SIZE;
        int i = 0;
        for (Chunk c : chunks)
            for (int x = 0; x < n; x++)
                for (int y = 0; y < n; y++)
                    for (int z = 0; z < n; z++)
                        c.set(x, y, z, data[i++]);
        modified = true;
    }

    /**
     * Tira a coluna da cena e da física; os dados dos blocos ficam (para o caso de ser guardada).
     *
     * @param space espaço físico das chunks (pode ser null)
     */
    public void unload(PhysicsSpace space) {
        node.removeFromParent();
        for (Chunk c : chunks) c.unload(space);
        meshed = false;
    }

    /**
     * Devolve uma chunk da coluna.
     *
     * @param cy índice vertical da chunk
     * @return a chunk, ou null se cy estiver fora da coluna
     */
    public Chunk getChunk(int cy) { return (cy >= 0 && cy < chunks.length) ? chunks[cy] : null; }

    /**
     * Devolve as chunks da coluna, de baixo para cima.
     *
     * @return o array interno de chunks
     */
    public Chunk[] getChunks() { return chunks; }

    /**
     * Devolve o nó da cena da coluna.
     *
     * @return o nó com os nós das chunks
     */
    public Node getNode() { return node; }

    /**
     * Devolve a posição da coluna.
     *
     * @return a posição em chunks
     */
    public ChunkPos getPos() { return pos; }

    /**
     * Diz se a coluna já tem malha e física na cena.
     *
     * @return true se já foi construída
     */
    public boolean isMeshed() { return meshed; }

    /**
     * Indica se a coluna tem malha e física na cena.
     *
     * @param meshed true depois de construída
     */
    public void setMeshed(boolean meshed) { this.meshed = meshed; }

    /**
     * Diz se o jogador alterou algum bloco da coluna.
     *
     * @return true se tem de ser guardada ao descarregar
     */
    public boolean isModified() { return modified; }

    /** Marca a coluna como alterada pelo jogador. */
    public void markModified() { modified = true; }
}
