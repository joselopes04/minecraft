package jogo.appstate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.asset.AssetNotFoundException;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.collision.CollisionResults;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.light.PointLight;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Ray;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.texture.Texture;

import jogo.WorldConfig;
import jogo.engine.RenderIndex;
import jogo.gameobject.GameObject;
import jogo.gameobject.character.Ally;
import jogo.gameobject.character.Npc;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.BucketItem;
import jogo.gameobject.item.DroppedItem;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolItem;
import jogo.gameobject.item.ToolMaterial;
import jogo.gameobject.item.ToolType;
import jogo.interaction.BlockPos;
import jogo.save.SaveGame;
import jogo.voxel.Chunk;
import jogo.voxel.VoxelBlockType;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;
import jogo.voxel.terrainGenerator.TerrainGenerator;

public class WorldAppState extends BaseAppState {

    private final Node rootNode;
    private final AssetManager assetManager;
    private final PhysicsSpace physicsSpace;
    private final Camera cam;
    private final InputAppState input;
    private PlayerAppState playerAppState;
    private RenderIndex renderIndex;

    // world root for easy cleanup
    private Node worldNode;
    private Node dropsNode;
    private VoxelWorld voxelWorld;
    private Vector3f spawnPosition;
    private AmbientLight ambient;
    private DirectionalLight sun;

    // Luzes dinâmicas de blocos (tocha e lava)
    private final Map<BlockPos, PointLight> blockLights = new HashMap<>();

    // Itens dropados no chão
    private final List<DroppedItem> droppedItems = new ArrayList<>();

    // Temporizador para queimar itens na lava em sequência
    private float lavaBurnCooldown = 0f;
    private static final float LAVA_BURN_INTERVAL = 0.25f;

    private final int saveSlot;
    private SaveGame save; // null = mundo novo
    private long seed;
    private BlockPos miningTarget;
    private int miningClicks;

    public WorldAppState(Node rootNode, AssetManager assetManager, PhysicsSpace physicsSpace, Camera cam,
            InputAppState input, int saveSlot, SaveGame save) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.physicsSpace = physicsSpace;
        this.cam = cam;
        this.input = input;
        this.saveSlot = saveSlot;
        this.save = save;
    }

    public void registerPlayerAppState(PlayerAppState playerAppState) {
        this.playerAppState = playerAppState;
    }

    public void setRenderIndex(RenderIndex renderIndex) {
        this.renderIndex = renderIndex;
    }

    @Override
    protected void initialize(Application app) {
        worldNode = new Node("World");
        rootNode.attachChild(worldNode);

        dropsNode = new Node("DroppedItems");
        worldNode.attachChild(dropsNode);

        // Lighting
        ambient = new AmbientLight();
        ambient.setColor(ColorRGBA.White.mult(0.75f));
        worldNode.addLight(ambient);

        sun = new DirectionalLight();
        sun.setDirection(new Vector3f(-0.35f, -1.3f, -0.25f).normalizeLocal()); // more top-down to reduce harsh contrast
        sun.setColor(ColorRGBA.White.mult(0.25f)); // slightly dimmer sun
        worldNode.addLight(sun);

        // Voxel world infinito: as colunas são geradas à medida que o jogador se aproxima
        // Mundo carregado usa a seed com que foi criado, para o terreno não alterado sair igual
        seed = (save != null) ? save.seed() : WorldConfig.Terrain.SEED;
        TerrainGenerator generator = new TerrainGenerator(seed);
        voxelWorld = new VoxelWorld(assetManager, WorldConfig.Terrain.HEIGHT, generator);
        if (save != null) {
            voxelWorld.importColumns(save.columns());
            voxelWorld.getContainers().putAll(save.containers());
            save = null; // liberta a memória dos blocos
        }
        worldNode.attachChild(voxelWorld.getNode());
    }

    // Ajusta as luzes do mundo à luminosidade do ciclo dia/noite (1 = dia)
    public void setBrightness(float b) {
        if (ambient != null) ambient.setColor(ColorRGBA.White.mult(0.75f * b));
        if (sun != null) sun.setColor(ColorRGBA.White.mult(0.25f * b));
    }

    /** Carrega já as colunas à volta de pos (usado para pôr o jogador onde estava no save). */
    public void preloadAround(Vector3f pos) {
        voxelWorld.loadAround(pos, 2, physicsSpace);
    }

    /** Guarda o mundo e o jogador em saves/mundoN.dat. */
    public void saveNow() {
        if (voxelWorld == null || playerAppState == null) return;
        Player p = playerAppState.getPlayer();
        Vector3f pos = playerAppState.getPosition();
        SaveGame s = new SaveGame(
                seed,
                voxelWorld.exportModifiedColumns(),
                new HashMap<>(voxelWorld.getContainers()),
                p.getHotbar(), p.getPersonalInventory(), p.getSelectedSlot(),
                pos.x, pos.y, pos.z, playerAppState.getYaw(), playerAppState.getPitch());
        try {
            s.save(saveSlot);
            System.out.println("Mundo " + saveSlot + " guardado");
        } catch (IOException e) {
            System.err.println("Erro ao guardar: " + e.getMessage());
        }
    }

    public Vector3f getRecommendedSpawnPosition() {
        // Carrega já um raio de 2 colunas à volta do spawn para o jogador não cair no vazio
        voxelWorld.loadAround(new Vector3f(Chunk.SIZE / 2f, 0, Chunk.SIZE / 2f), 2, physicsSpace);
        if (spawnPosition == null)
            spawnPosition = voxelWorld.getRecommendedSpawn();
        return spawnPosition.clone();
    }

    public VoxelWorld getVoxelWorld() {
        return voxelWorld;
    }

    @Override
    public void update(float tpf) {
        if (input != null && input.consumeSaveRequested()) saveNow();

        if (lavaBurnCooldown > 0f) {
            lavaBurnCooldown -= tpf;
        }

        voxelWorld.update(cam.getLocation(), physicsSpace); // carrega/descarrega colunas à volta do jogador
        updateDroppedItems(tpf);

        if (input != null && input.isMouseCaptured() && input.consumeBreakRequested()) {
            Item held = (playerAppState != null && playerAppState.getPlayer() != null)
                    ? playerAppState.getPlayer().getSelectedItem()
                    : null;
            int handDamage = 5;
            int damage = handDamage + ((held instanceof ToolItem tool) ? Math.round(tool.getDamage()) : 0);
            boolean isSword = (held instanceof ToolItem tool && tool.getType() == ToolType.SWORD);

            boolean hitEntity = false;
            var hit = voxelWorld.pickFirstSolid(cam, 6f); // reach distance ~6
            float maxEntityDist = hit
                    .map(cell -> cam.getLocation().distance(new Vector3f(cell.x() + 0.5f, cell.y() + 0.5f, cell.z() + 0.5f)))
                    .orElse(6f);

            Spatial gameObjects = rootNode.getChild("GameObjects");
            if (gameObjects != null) {
                Ray ray = new Ray(cam.getLocation(), cam.getDirection().normalize());
                ray.setLimit(6f);
                CollisionResults results = new CollisionResults();
                gameObjects.collideWith(ray, results);
                if (results.size() > 0 && results.getClosestCollision().getDistance() <= maxEntityDist) {
                    Spatial hitSpatial = results.getClosestCollision().getGeometry();
                    GameObject obj = findRegistered(hitSpatial);
                    if (obj instanceof Npc npc) {
                        Vector3f camDir = cam.getDirection();
                        npc.hit(damage, camDir.x, camDir.z);
                        hitEntity = true;

                        // Ataque em área da espada: acerta outros mobs próximos, exceto Ally
                        if (isSword && gameObjects instanceof Node goNode) {
                            Vector3f hitPoint = results.getClosestCollision().getContactPoint();
                            for (Spatial child : goNode.getChildren()) {
                                GameObject other = findRegistered(child);
                                if (other instanceof Npc otherNpc && !(otherNpc instanceof Ally) && otherNpc != npc) {
                                    if (child.getWorldTranslation().distance(hitPoint) <= 3.0f) {
                                        otherNpc.hit(damage, camDir.x, camDir.z);
                                    }
                                }
                            }
                        }

                        // Gasta durabilidade da ferramenta ao atacar
                        damageHeldTool(held);
                    }
                }
            }

            if (!hitEntity) {
                hit.ifPresent(cell -> {
                    VoxelBlockType brokenType = voxelWorld.getBlockType(cell.x(), cell.y(), cell.z());
                    int required = requiredClicksToBreak(brokenType, held);
                    if (required < 0) {
                        miningTarget = null;
                        miningClicks = 0;
                        return; // ferramenta insuficiente: não parte o bloco
                    }
                    BlockPos pos = new BlockPos(cell.x(), cell.y(), cell.z());
                    if (!pos.equals(miningTarget)) {
                        miningTarget = pos;
                        miningClicks = 0;
                    }
                    miningClicks++;
                    if (miningClicks < required) {
                        return;
                    }
                    miningTarget = null;
                    miningClicks = 0;

                    if (voxelWorld.breakAt(cell.x(), cell.y(), cell.z())) {
                        removeBlockLight(cell.x(), cell.y(), cell.z());
                        voxelWorld.applyGravity(cell.x(), cell.y() + 1, cell.z());
                        voxelWorld.rebuildDirtyChunks(physicsSpace);
                        // Gasta durabilidade da ferramenta ao partir o bloco
                        damageHeldTool(held);
                        if (playerAppState != null) {
                            playerAppState.refreshPhysics();
                            Item drop = brokenType.createDrop();
                            if (drop != null) {
                                Vector3f dropPos = new Vector3f(cell.x() + 0.5f, cell.y() + 0.5f, cell.z() + 0.5f);
                                Vector3f dropVel = new Vector3f(0f, 3.0f, 0f);
                                spawnDrop(drop, dropPos, dropVel);
                            }
                        }
                    }
                });
            }
        }

        // Botão direito: baldes, queimar itens na lava ou colocar blocos
        if (input != null && input.isMouseCaptured() && input.consumePlaceRequested()) {
            if (playerAppState != null && playerAppState.getPlayer() != null) {
                Player player = playerAppState.getPlayer();
                Item selected = player.getSelectedItem();

                if (selected != null) {
                    // 1. Interação com Balde (apanhar ou despejar líquidos)
                    if (selected instanceof BucketItem bucket) {
                        handleBucketInteraction(player, bucket);
                    } else if (!tryBurnItemInLava(player, selected)
                            && selected.getBlockId() >= 0 && selected.getQuantity() > 0) {
                        // 2. Colocação normal de blocos (estilo Minecraft)
                        var target = voxelWorld.pickPlaceTarget(cam, 6f);
                        target.ifPresent(cell -> {
                            if (!overlapsPlayer(cell.x(), cell.y(), cell.z())
                                    && voxelWorld.placeAt(cell.x(), cell.y(), cell.z(), selected.getBlockId())) {
                                VoxelBlockType placedType = voxelWorld.getBlockType(cell.x(), cell.y(), cell.z());
                                handleLightOnPlace(cell.x(), cell.y(), cell.z(), placedType);

                                selected.addQuantity(-1);
                                voxelWorld.applyGravity(cell.x(), cell.y(), cell.z()); // areia colocada no ar cai
                                // Remove a referência do slot quando a pilha chega a 0 para libertar o compartimento
                                if (selected.getQuantity() <= 0) {
                                    player.getHotbar().setItem(player.getSelectedSlot(), null);
                                }
                                voxelWorld.rebuildDirtyChunks(physicsSpace);
                                playerAppState.refreshPhysics();
                            }
                        });
                    }
                }
            }
        }

        if (input != null && input.consumeToggleShadingRequested()) {
            voxelWorld.toggleRenderDebug();
        }
    }

    /**
     * Larga 1 unidade do item selecionado na hotbar à frente do jogador.
     * Pode ser chamado a partir de uma tecla (ex.: Q).
     */
    public void dropSelectedItem() {
        if (playerAppState == null || playerAppState.getPlayer() == null) return;
        Player player = playerAppState.getPlayer();
        Item selected = player.getSelectedItem();
        if (selected == null || selected.getQuantity() <= 0) return;

        Item dropped = selected.copyWithQuantity(1);
        selected.addQuantity(-1);
        if (selected.getQuantity() <= 0) {
            player.getHotbar().setItem(player.getSelectedSlot(), null);
        }

        Vector3f spawnPos = cam.getLocation().add(cam.getDirection().mult(0.8f));
        Vector3f velocity = cam.getDirection().normalize().mult(5f);
        velocity.y = Math.max(velocity.y, 1.5f);
        spawnDrop(dropped, spawnPos, velocity);
    }

    private void spawnDrop(Item item, Vector3f pos, Vector3f initialVelocity) {
        if (dropsNode == null || item == null) return;
        Geometry geom = new Geometry("Drop_" + item.getName(), new Box(0.15f, 0.15f, 0.15f));
        Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        String texPath = item.getTexturePath();
        if (texPath != null) {
            try {
                Texture tex = assetManager.loadTexture(texPath);
                tex.setMagFilter(Texture.MagFilter.Nearest);
                tex.setMinFilter(Texture.MinFilter.NearestNoMipMaps);
                mat.setTexture("ColorMap", tex);
                mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
            } catch (AssetNotFoundException e) {
                mat.setColor("Color", ColorRGBA.Yellow);
            }
        } else {
            mat.setColor("Color", ColorRGBA.Yellow);
        }
        geom.setMaterial(mat);
        geom.setLocalTranslation(pos);
        dropsNode.attachChild(geom);
        droppedItems.add(new DroppedItem(item, geom, initialVelocity));
    }

    private void updateDroppedItems(float tpf) {
        if (droppedItems.isEmpty() || playerAppState == null || playerAppState.getPlayer() == null) return;
        Player player = playerAppState.getPlayer();
        Vector3f playerPos = playerAppState.getPosition().add(0f, 0.9f, 0f);

        Iterator<DroppedItem> it = droppedItems.iterator();
        while (it.hasNext()) {
            DroppedItem drop = it.next();
            Vector3f p = drop.getPosition();
            int bx = (int) Math.floor(p.x);
            int by = (int) Math.floor(p.y - 0.3f);
            int bz = (int) Math.floor(p.z);
            float groundY = (voxelWorld.getBlock(bx, by, bz) != VoxelPalette.AIR_ID) ? (by + 1f) : -100f;

            drop.update(tpf, groundY);

            if (drop.canPickup() && drop.getPosition().distance(playerPos) <= 1.5f) {
                if (player.collectItem(drop.getItem())) {
                    drop.getSpatial().removeFromParent();
                    it.remove();
                }
            }
        }
    }

    private void handleLightOnPlace(int x, int y, int z, VoxelBlockType type) {
        if (type == null) return;
        String name = type.getName().toLowerCase();
        if (name.contains("torch")) {
            addBlockLight(x, y, z, new ColorRGBA(1.0f, 0.8f, 0.4f, 1f), 10f);
        } else if (name.contains("lava")) {
            addBlockLight(x, y, z, new ColorRGBA(1.0f, 0.35f, 0.05f, 1f), 8f);
        }
    }

    private void addBlockLight(int x, int y, int z, ColorRGBA color, float radius) {
        BlockPos pos = new BlockPos(x, y, z);
        if (blockLights.containsKey(pos)) return;

        PointLight light = new PointLight();
        light.setPosition(new Vector3f(x + 0.5f, y + 0.6f, z + 0.5f));
        light.setColor(color);
        light.setRadius(radius);
        worldNode.addLight(light);
        blockLights.put(pos, light);
    }

    private void removeBlockLight(int x, int y, int z) {
        PointLight light = blockLights.remove(new BlockPos(x, y, z));
        if (light != null) {
            worldNode.removeLight(light);
        }
    }

    private void handleBucketInteraction(Player player, BucketItem bucket) {
        if (bucket.getContent() == BucketItem.Content.EMPTY) {
            // Tenta apanhar um líquido (água ou lava)
            var liquidHit = voxelWorld.pickFirstLiquid(cam, 6f);
            liquidHit.ifPresent(cell -> {
                VoxelBlockType targetType = voxelWorld.getBlockType(cell.x(), cell.y(), cell.z());
                if (targetType == null) return;
                String name = targetType.getName().toLowerCase();
                BucketItem.Content filled = null;
                if (name.contains("water")) {
                    filled = BucketItem.Content.WATER_ID;
                } else if (name.contains("lava")) {
                    filled = BucketItem.Content.LAVA_ID;
                }
                if (filled != null && voxelWorld.breakAt(cell.x(), cell.y(), cell.z())) {
                    removeBlockLight(cell.x(), cell.y(), cell.z());
                    voxelWorld.rebuildDirtyChunks(physicsSpace);
                    playerAppState.refreshPhysics();

                    bucket.addQuantity(-1);
                    BucketItem filledBucket = new BucketItem(filled);
                    if (bucket.getQuantity() <= 0) {
                        player.getHotbar().setItem(player.getSelectedSlot(), filledBucket);
                    } else {
                        player.collectItem(filledBucket);
                    }
                }
            });
        } else {
            // Despeja o líquido do balde no bloco adjacente
            var target = voxelWorld.pickPlaceTarget(cam, 6f);
            target.ifPresent(cell -> {
                int liquidId = bucket.getContent().blockId;
                if (liquidId >= 0 && voxelWorld.placeAt(cell.x(), cell.y(), cell.z(), (byte) liquidId)) {
                    if (bucket.getContent() == BucketItem.Content.LAVA_ID) {
                        addBlockLight(cell.x(), cell.y(), cell.z(), new ColorRGBA(1.0f, 0.35f, 0.05f, 1f), 8f);
                    }
                    voxelWorld.rebuildDirtyChunks(physicsSpace);
                    playerAppState.refreshPhysics();
                    player.getHotbar().setItem(player.getSelectedSlot(), new BucketItem(BucketItem.Content.EMPTY));
                }
            });
        }
    }

    /**
     * Se o jogador apontar para a lava com um item selecionado, queima 1 unidade por interação.
     * @return true se a interação foi consumida pela lava.
     */
    private boolean tryBurnItemInLava(Player player, Item selected) {
        if (lavaBurnCooldown > 0f) return false;
        var liquidHit = voxelWorld.pickFirstLiquid(cam, 6f);
        if (liquidHit.isEmpty()) return false;

        var cell = liquidHit.get();
        VoxelBlockType targetType = voxelWorld.getBlockType(cell.x(), cell.y(), cell.z());
        if (targetType == null || !targetType.getName().toLowerCase().contains("lava")) {
            return false;
        }

        selected.addQuantity(-1);
        if (selected.getQuantity() <= 0) {
            player.getHotbar().setItem(player.getSelectedSlot(), null);
        }
        lavaBurnCooldown = LAVA_BURN_INTERVAL;
        return true;
    }

    /**
     * Gasta 1 de durabilidade da ferramenta equipada.
     * Se a durabilidade chegar a 0, remove a ferramenta do slot da hotbar.
     */
    private void damageHeldTool(Item held) {
        if (held instanceof ToolItem tool && playerAppState != null && playerAppState.getPlayer() != null) {
            if (tool.consumeDurability(1)) {
                Player player = playerAppState.getPlayer();
                player.getHotbar().setItem(player.getSelectedSlot(), null);
            }
        }
    }

    /**
     * Impede que o jogador coloque um bloco exatamente dentro do próprio
     * corpo/cabeça, comparando a caixa AABB do bloco [bx..bx+1] com o volume
     * aproximado do jogador.
     */
    private boolean overlapsPlayer(int bx, int by, int bz) {
        Vector3f eye = cam.getLocation();
        float pMinX = eye.x - 0.35f, pMaxX = eye.x + 0.35f;
        float pMinY = eye.y - 1.65f, pMaxY = eye.y + 0.15f;
        float pMinZ = eye.z - 0.35f, pMaxZ = eye.z + 0.35f;

        return pMaxX > bx && pMinX < (bx + 1f)
                && pMaxY > by && pMinY < (by + 1f)
                && pMaxZ > bz && pMinZ < (bz + 1f);
    }

    /**
     * Número de cliques necessários para partir o bloco com o item na mão.
     * Retorna -1 se o item/picareta for insuficiente (o bloco não parte).
     */
    private int requiredClicksToBreak(VoxelBlockType type, Item held) {
        if (!type.isBreakable()) {
            return -1; // bloco inquebrável (ex. bedrock): nenhuma ferramenta o parte
        }
        String name = type.getName().toLowerCase();
        ToolItem tool = (held instanceof ToolItem t) ? t : null;
        boolean isPickaxe = tool != null && tool.getType() == ToolType.PICKAXE;
        if (tool != null && tool.getType() == ToolType.SWORD) {
            return -1; // com a espada na mão não parte nenhum bloco
        }

        // Minérios e blocos de minério: exigem picareta do tier adequado
        if (name.contains("diamond") || name.contains("emerald") || name.contains("gold")) {
            if (!isPickaxe) return -1;
            ToolMaterial mat = tool.getMaterial();
            return (mat == ToolMaterial.IRON || mat == ToolMaterial.DIAMOND) ? 1 : -1;
        }
        if (name.contains("iron")) {
            if (!isPickaxe) return -1;
            ToolMaterial mat = tool.getMaterial();
            return (mat == ToolMaterial.STONE || mat == ToolMaterial.IRON || mat == ToolMaterial.DIAMOND) ? 1 : -1;
        }
        if (name.contains("stone") || name.contains("coal") || name.contains("furnace")) {
            return isPickaxe ? 1 : -1; // pedra e carvão exigem qualquer picareta
        }

        // Madeira: 2 cliques
        if (name.contains("wood") || name.contains("log") || name.contains("plank")
                || name.contains("chest") || name.contains("crafting_table")) {
            return 2;
        }

        // Blocos moles (terra, relva, areia, etc.): 1 clique
        return 1;
    }

    private GameObject findRegistered(Spatial s) {
        if (renderIndex == null)
            return null;
        Spatial cur = s;
        while (cur != null) {
            GameObject obj = renderIndex.lookup(cur);
            if (obj != null)
                return obj;
            cur = cur.getParent();
        }
        return null;
    }

    @Override
    protected void cleanup(Application app) {
        blockLights.clear();
        droppedItems.clear();
        if (worldNode != null) {
            // Remove all physics controls under worldNode
            worldNode.depthFirstTraversal(spatial -> {
                RigidBodyControl rbc = spatial.getControl(RigidBodyControl.class);
                if (rbc != null) {
                    physicsSpace.remove(rbc);
                    spatial.removeControl(rbc);
                }
            });
            worldNode.removeFromParent();
            worldNode = null;
            dropsNode = null;
        }
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }

    public byte getBlockAt(int x, int y, int z) {
        if (voxelWorld == null)
            return VoxelPalette.AIR_ID;
        return voxelWorld.getBlock(x, y, z);
    }
}
