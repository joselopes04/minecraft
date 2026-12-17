package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.collision.CollisionResults;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Ray;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;

import jogo.WorldConfig;
import jogo.engine.RenderIndex;
import jogo.gameobject.GameObject;
import jogo.gameobject.character.Npc;
import jogo.voxel.Chunk;
import jogo.voxel.VoxelWorld;
import jogo.voxel.terrainGenerator.TerrainGenerator;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SandItem;
import jogo.gameobject.item.StoneItem;
import jogo.gameobject.item.DirtItem;
import jogo.gameobject.item.GrassItem;
import jogo.gameobject.item.ChestItem;
import jogo.gameobject.item.CraftingTableItem;
import jogo.gameobject.item.FurnaceItem;
import jogo.gameobject.item.WoodItem;
import jogo.voxel.blocks.WoodBlock;
import jogo.voxel.VoxelBlockType;
import jogo.voxel.blocks.SandBlockType;
import jogo.voxel.blocks.StoneBlockType;
import jogo.voxel.blocks.ChestBlockType;
import jogo.voxel.blocks.CraftingTableBlockType;
import jogo.voxel.blocks.FurnaceBlockType;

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
    private VoxelWorld voxelWorld;
    private com.jme3.math.Vector3f spawnPosition;

    public WorldAppState(Node rootNode, AssetManager assetManager, PhysicsSpace physicsSpace, Camera cam,
            InputAppState input) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.physicsSpace = physicsSpace;
        this.cam = cam;
        this.input = input;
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

        // Lighting
        AmbientLight ambient = new AmbientLight();
        ambient.setColor(ColorRGBA.White.mult(0.75f));
        worldNode.addLight(ambient);

        DirectionalLight sun = new DirectionalLight();
        sun.setDirection(new Vector3f(-0.35f, -1.3f, -0.25f).normalizeLocal()); // more top-down to reduce harsh
                                                                                // contrast
        sun.setColor(ColorRGBA.White.mult(0.25f)); // slightly dimmer sun
        worldNode.addLight(sun);

        // Voxel world infinito: as colunas são geradas à medida que o jogador se aproxima
        TerrainGenerator generator = new TerrainGenerator(WorldConfig.Terrain.SEED);
        voxelWorld = new VoxelWorld(assetManager, WorldConfig.Terrain.HEIGHT, generator);
        worldNode.attachChild(voxelWorld.getNode());
    }

    public com.jme3.math.Vector3f getRecommendedSpawnPosition() {
        // Carrega já um raio de 2 colunas à volta do spawn para o jogador não cair no vazio
        voxelWorld.loadAround(new Vector3f(Chunk.SIZE / 2f, 0, Chunk.SIZE / 2f), 2, physicsSpace);
        if (spawnPosition == null) spawnPosition = voxelWorld.getRecommendedSpawn();
        return spawnPosition.clone();
    }

    public VoxelWorld getVoxelWorld() {
        return voxelWorld;
    }

    @Override
    public void update(float tpf) {
        voxelWorld.update(cam.getLocation(), physicsSpace); // carrega/descarrega colunas à volta do jogador

        if (input != null && input.isMouseCaptured() && input.consumeBreakRequested()) {
                       boolean hitEntity = false;
            var hit = voxelWorld.pickFirstSolid(cam, 6f); // reach distance ~6
            float maxEntityDist = hit
                    .map(cell -> cam.getLocation().distance(new Vector3f(cell.x + 0.5f, cell.y + 0.5f, cell.z + 0.5f)))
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
                        npc.hit(20, camDir.x, camDir.z);
                        hitEntity = true;
            if (!hitEntity) {
                hit.ifPresent(cell -> {
                    VoxelBlockType brokenType = voxelWorld.getBlockType(cell.x, cell.y, cell.z);
                    if (voxelWorld.breakAt(cell.x, cell.y, cell.z)) {
                        voxelWorld.applyGravity(cell.x, cell.y + 1, cell.z);
                        voxelWorld.rebuildDirtyChunks(physicsSpace);
                        if (playerAppState != null) {
                            playerAppState.refreshPhysics();
                            if (brokenType instanceof StoneBlockType stone && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new StoneItem(stone.getStone(), stone.getPart()));
                            } else if (brokenType.getName().equals("dirt") && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new DirtItem());
                            } else if (brokenType.getName().equals("grass") && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new GrassItem());
                            } else if (brokenType instanceof CraftingTableBlockType && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new CraftingTableItem());
                            } else if (brokenType instanceof ChestBlockType && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new ChestItem());
                            } else if (brokenType instanceof FurnaceBlockType && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new FurnaceItem());
                            } else if (brokenType instanceof SandBlockType && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new SandItem());
                            } else if (brokenType instanceof WoodBlock wood && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new WoodItem(wood.getWood(), wood.getPart()));
                            }
                    }
                }
            }

            if (!hitEntity) {
                var hit = voxelWorld.pickFirstSolid(cam, 6f); // reach distance ~6
                hit.ifPresent(cell -> {
                    // Obtém o tipo do bloco ANTES de o partir, pois breakAt substitui-o por ar
                    VoxelBlockType brokenType = voxelWorld.getBlockType(cell.x, cell.y, cell.z);
                    if (voxelWorld.breakAt(cell.x, cell.y, cell.z)) {
                        voxelWorld.rebuildDirtyChunks(physicsSpace);
                        if (playerAppState != null) {
                            playerAppState.refreshPhysics();
                            // Se o bloco partido for pedra, converte-o no item "stone" e envia para o
                            // inventário
                            if (brokenType instanceof StoneBlockType && playerAppState.getPlayer() != null) {
                                playerAppState.getPlayer().collectItem(new StoneItem());
                            }
                        }
                    }
                });
            }
        }

        // Colocação de blocos com o botão direito do rato (estilo Minecraft)
        if (input != null && input.isMouseCaptured() && input.consumePlaceRequested()) {
            if (playerAppState != null && playerAppState.getPlayer() != null) {
                Player player = playerAppState.getPlayer();
                Item selected = player.getSelectedItem();
                if (selected != null && selected.getBlockId() >= 0 && selected.getQuantity() > 0) {
                    var target = voxelWorld.pickPlaceTarget(cam, 6f);
                    target.ifPresent(cell -> {
                        if (!overlapsPlayer(cell.x, cell.y, cell.z)
                                && voxelWorld.placeAt(cell.x, cell.y, cell.z, selected.getBlockId())) {
                            selected.addQuantity(-1);
                            voxelWorld.applyGravity(cell.x, cell.y, cell.z); // areia colocada no ar cai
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

        if (input != null && input.consumeToggleShadingRequested()) {
            voxelWorld.toggleRenderDebug();
        }
    }

    /**
     * Impede que o jogador coloque um bloco exatamente dentro do próprio
     * corpo/cabeça,
     * comparando a caixa AABB do bloco [bx..bx+1] com o volume aproximado do
     * jogador.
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
            return jogo.voxel.VoxelPalette.AIR_ID;
        return voxelWorld.getBlock(x, y, z);
    }
}