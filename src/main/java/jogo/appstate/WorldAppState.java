package jogo.appstate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.collision.CollisionResults;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Quaternion;
import com.jme3.math.Ray;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;

import static jogo.config.PlayerConfig.Combat.HAND_DAMAGE;
import static jogo.config.PlayerConfig.Interaction.BREAK_REACH;

import jogo.config.WorldConfig;
import jogo.engine.RenderIndex;
import jogo.framework.math.Vec3;
import jogo.gameobject.GameObject;
import jogo.gameobject.character.Ally;
import jogo.gameobject.character.Npc;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.BucketItem;
import jogo.gameobject.item.DroppedItem;
import jogo.gameobject.item.DroppedItemManager;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolItem;
import jogo.gameobject.item.ToolType;
import jogo.interaction.BlockPos;
import jogo.save.SaveGame;
import jogo.save.ScoreTracker;
import jogo.voxel.Chunk;
import jogo.voxel.VoxelBlockType;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;
import jogo.voxel.terrain.TerrainGenerator;

/**
 * Mundo em jogo: cria o VoxelWorld (novo ou vindo do save), carrega as colunas à volta do jogador,
 * trata de partir e colocar blocos, dos itens no chão, das fornalhas e da gravação do mundo.
 */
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

    // Itens largados no chão: a lógica está no DroppedItemManager (sem jME); aqui ficam só os visuais
    private final Map<DroppedItem, Spatial> dropVisualsByItem = new HashMap<>();
    private final DroppedItemManager droppedItems = new DroppedItemManager(this::removeDropVisual);
    private final Quaternion dropRotation = new Quaternion(); // reutilizado para rodar os visuais
    private DropVisualFactory dropVisuals;

    // Temporizador para queimar itens na lava em sequência
    private float lavaBurnCooldown = 0f;
    private static final float LAVA_BURN_INTERVAL = 0.25f;

    private final int saveSlot;
    private SaveGame save; // null = mundo novo
    private long seed;
    private BlockPos miningTarget;
    private int miningClicks;

    /**
     * Cria o AppState do mundo.
     *
     * @param rootNode nó da cena onde fica o mundo
     * @param assetManager para carregar texturas
     * @param physicsSpace espaço físico dos blocos
     * @param cam câmara do jogador (para o raio de partir/colocar)
     * @param input pedidos do teclado e do rato
     * @param saveSlot número do mundo (1 a 5)
     * @param save save a carregar, ou null para um mundo novo
     */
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

    /**
     * Liga o AppState do jogador (chamado pelo construtor de PlayerAppState).
     *
     * @param playerAppState o AppState do jogador
     */
    public void registerPlayerAppState(PlayerAppState playerAppState) {
        this.playerAppState = playerAppState;
    }

    /**
     * Define o índice onde se registam os visuais (usado pela interação).
     *
     * @param renderIndex índice spatial → GameObject
     */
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
        seed = (save != null) ? save.seed() : WorldConfig.World.SEED;
        TerrainGenerator generator = new TerrainGenerator(seed);
        voxelWorld = new VoxelWorld(assetManager, WorldConfig.World.HEIGHT, generator);
        if (save != null) {
            voxelWorld.importColumns(save.columns());
            voxelWorld.importContainers(save.containers());
        }
        worldNode.attachChild(voxelWorld.getNode());
        dropVisuals = new DropVisualFactory(assetManager, voxelWorld.getPalette());
        if (save != null && save.drops() != null) { // repõe os itens no chão (saves antigos: null)
            for (SaveGame.DropSave d : save.drops()) spawnDrop(d.item(), new Vector3f(d.x(), d.y(), d.z()), new Vector3f(), d.age());
        }
        save = null; // liberta a memória dos blocos
    }

    /**
     * Ajusta as luzes do mundo à luminosidade do ciclo dia/noite.
     *
     * @param b luminosidade (1 = dia)
     */
    public void setBrightness(float b) {
        if (ambient != null) ambient.setColor(ColorRGBA.White.mult(0.75f * b));
        if (sun != null) sun.setColor(ColorRGBA.White.mult(0.25f * b));
    }

    /**
     * Carrega já as colunas à volta de pos (usado para pôr o jogador onde estava no save).
     *
     * @param pos posição à volta da qual se carregam as colunas
     */
    public void preloadAround(Vector3f pos) {
        voxelWorld.loadAround(pos, 2, physicsSpace);
    }

    /**
     * Devolve o número deste mundo.
     *
     * @return o número do mundo (1 a 5), usado também na leaderboard
     */
    public int getSaveSlot() {
        return saveSlot;
    }

    /** Guarda o mundo e o jogador em saves/mundoN.dat. */
    public void saveNow() {
        if (voxelWorld == null || playerAppState == null) return;
        Player p = playerAppState.getPlayer();
        Vector3f pos = playerAppState.getPosition();
        NpcAppState npcState = getState(NpcAppState.class);
        ScoreTracker scores = npcState != null ? npcState.getScores() : null;
        DayNightAppState dayNight = getState(DayNightAppState.class);
        List<SaveGame.DropSave> drops = new ArrayList<>();
        for (DroppedItem d : droppedItems.getDrops()) {
            Vec3 dp = d.getPosition();
            drops.add(new SaveGame.DropSave(d.getItem(), dp.x, dp.y, dp.z, d.getAge()));
        }
        SaveGame s = new SaveGame(
                seed,
                voxelWorld.exportModifiedColumns(),
                new HashMap<>(voxelWorld.getContainers()),
                p.getHotbar(), p.getPersonalInventory(), p.getSelectedSlot(),
                pos.x, pos.y, pos.z, playerAppState.getYaw(), playerAppState.getPitch(),
                scores != null ? scores.getBest() : 0,
                scores != null ? scores.getWorldTop() : null,
                p.getHealth(),
                dayNight != null ? dayNight.getDay() : 1, dayNight != null ? dayNight.getTime() : 0f,
                scores != null ? scores.getCurrentKills() : 0,
                npcState != null ? npcState.exportNpcs() : null,
                drops);
        try {
            s.save(saveSlot);
            System.out.println("Mundo " + saveSlot + " guardado");
        } catch (IOException e) {
            System.err.println("Erro ao guardar: " + e.getMessage());
        }
    }

    /**
     * Posição onde o jogador nasce, num sítio seguro perto da origem. Carrega primeiro as colunas
     * à volta, para o jogador não cair no vazio.
     *
     * @return cópia da posição de spawn
     */
    public Vector3f getRecommendedSpawnPosition() {
        // Carrega já um raio de 2 colunas à volta do spawn para o jogador não cair no vazio
        voxelWorld.loadAround(new Vector3f(Chunk.SIZE / 2f, 0, Chunk.SIZE / 2f), 2, physicsSpace);
        if (spawnPosition == null)
            spawnPosition = voxelWorld.getRecommendedSpawn();
        return spawnPosition.clone();
    }

    /**
     * Devolve o mundo voxel.
     *
     * @return o mundo voxel (null antes de o AppState ser inicializado)
     */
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
        updateFurnaces(tpf);

        if (input != null && input.consumeDropRequested()) dropSelectedItem();

        if (input != null && input.isMouseCaptured() && input.consumeBreakRequested()) {
            handleBreakRequest();
        }
        // Botão direito: baldes, queimar itens na lava ou colocar blocos
        if (input != null && input.isMouseCaptured() && input.consumePlaceRequested()) {
            handlePlaceRequest();
        }

        if (input != null && input.consumeToggleShadingRequested()) {
            voxelWorld.toggleRenderDebug();
        }
    }

    /** Faz as fornalhas trabalhar; quando alguma acende ou apaga, o bloco muda e a física é refeita. */
    private void updateFurnaces(float tpf) {
        if (voxelWorld.updateFurnaces(tpf)) {
            voxelWorld.rebuildDirtyChunks(physicsSpace);
            if (playerAppState != null) playerAppState.refreshPhysics();
        }
    }

    /** O item na mão do jogador, ou null. */
    private Item currentHeldItem() {
        return (playerAppState != null && playerAppState.getPlayer() != null)
                ? playerAppState.getPlayer().getSelectedItem()
                : null;
    }

    /** Botão esquerdo: ataca o NPC na mira ou, se não houver nenhum à frente do bloco, parte o bloco. */
    private void handleBreakRequest() {
        Item held = currentHeldItem();
        var hit = voxelWorld.pickFirstSolid(cam, BREAK_REACH);
        float maxEntityDist = hit
                .map(cell -> cam.getLocation().distance(new Vector3f(cell.x() + 0.5f, cell.y() + 0.5f, cell.z() + 0.5f)))
                .orElse(BREAK_REACH);

        if (!tryAttackNpc(held, maxEntityDist)) {
            hit.ifPresent(cell -> mineBlock(cell, held));
        }
    }

    /** Dano de um ataque: o da mão mais o da ferramenta, se houver. */
    private static int attackDamage(Item held) {
        return HAND_DAMAGE + ((held instanceof ToolItem tool) ? Math.round(tool.getDamage()) : 0);
    }

    /**
     * Ataca o NPC mais próximo na mira, se estiver mais perto do que o bloco apontado.
     * @return true se acertou num NPC
     */
    private boolean tryAttackNpc(Item held, float maxEntityDist) {
        Spatial gameObjects = rootNode.getChild("GameObjects");
        if (gameObjects == null || renderIndex == null) return false;

        Ray ray = new Ray(cam.getLocation(), cam.getDirection().normalize());
        ray.setLimit(BREAK_REACH);
        CollisionResults results = new CollisionResults();
        gameObjects.collideWith(ray, results);
        if (results.size() == 0 || results.getClosestCollision().getDistance() > maxEntityDist) return false;

        GameObject obj = renderIndex.lookupHierarchy(results.getClosestCollision().getGeometry());
        if (!(obj instanceof Npc npc)) return false;

        int damage = attackDamage(held);
        Vector3f camDir = cam.getDirection();
        npc.hit(damage, camDir.x, camDir.z);
        boolean isSword = held instanceof ToolItem tool && tool.getType() == ToolType.SWORD;
        if (isSword && gameObjects instanceof Node goNode) {
            sweepAttack(goNode, npc, results.getClosestCollision().getContactPoint(), damage, camDir);
        }
        damageHeldTool(held); // Gasta durabilidade da ferramenta ao atacar
        return true;
    }

    /** Ataque em área da espada: acerta outros mobs a até 3 blocos do ponto de impacto, exceto Ally. */
    private void sweepAttack(Node gameObjects, Npc target, Vector3f hitPoint, int damage, Vector3f camDir) {
        for (Spatial child : gameObjects.getChildren()) {
            GameObject other = renderIndex.lookupHierarchy(child);
            if (other instanceof Npc otherNpc && !(otherNpc instanceof Ally) && otherNpc != target
                    && child.getWorldTranslation().distance(hitPoint) <= 3.0f) {
                otherNpc.hit(damage, camDir.x, camDir.z);
            }
        }
    }

    /** Conta um clique no bloco; parte-o quando chegar aos cliques que a sua dureza exige. */
    private void mineBlock(BlockPos cell, Item held) {
        VoxelBlockType brokenType = voxelWorld.getBlockType(cell.x(), cell.y(), cell.z());
        int required = brokenType.clicksToBreak(held); // cada bloco sabe a sua dureza
        if (required == VoxelBlockType.CANNOT_BREAK) {
            miningTarget = null;
            miningClicks = 0;
            return; // ferramenta insuficiente: não parte o bloco
        }
        if (!cell.equals(miningTarget)) {
            miningTarget = cell;
            miningClicks = 0;
        }
        miningClicks++;
        if (miningClicks < required) {
            return;
        }
        miningTarget = null;
        miningClicks = 0;
        breakBlock(cell, brokenType, held);
    }

    /** Parte o bloco, deixa cair o que estava por cima, gasta a ferramenta e larga o drop. */
    private void breakBlock(BlockPos cell, VoxelBlockType brokenType, Item held) {
        if (!voxelWorld.breakAt(cell.x(), cell.y(), cell.z())) return;
        voxelWorld.applyGravity(cell.x(), cell.y() + 1, cell.z());
        voxelWorld.rebuildDirtyChunks(physicsSpace);
        damageHeldTool(held); // Gasta durabilidade da ferramenta ao partir o bloco
        if (playerAppState == null) return;

        playerAppState.refreshPhysics();
        Item drop = brokenType.createDrop();
        if (drop != null) {
            Vector3f dropPos = new Vector3f(cell.x() + 0.5f, cell.y() + 0.5f, cell.z() + 0.5f);
            spawnDrop(drop, dropPos, new Vector3f(0f, 3.0f, 0f), 0f);
        }
    }

    /** Botão direito: usa o balde, queima o item na lava (itens que não são blocos) ou coloca o bloco. */
    private void handlePlaceRequest() {
        if (playerAppState == null || playerAppState.getPlayer() == null) return;
        Player player = playerAppState.getPlayer();
        Item selected = player.getSelectedItem();
        if (selected == null) return;

        if (selected instanceof BucketItem bucket) {
            handleBucketInteraction(player, bucket);
        } else if (selected.getBlockId() < 0) {
            tryBurnItemInLava(player, selected);
        } else if (selected.getQuantity() > 0) {
            placeSelectedBlock(player, selected);
        }
    }

    /** Coloca 1 unidade do bloco selecionado na célula apontada (estilo Minecraft). */
    private void placeSelectedBlock(Player player, Item selected) {
        voxelWorld.pickPlaceTarget(cam, BREAK_REACH).ifPresent(cell -> {
            if (overlapsPlayer(cell.x(), cell.y(), cell.z())
                    || !voxelWorld.placeAt(cell.x(), cell.y(), cell.z(), selected.getBlockId())) {
                return;
            }
            selected.addQuantity(-1);
            voxelWorld.applyGravity(cell.x(), cell.y(), cell.z()); // areia colocada no ar cai
            // Remove a referência do slot quando a pilha chega a 0 para libertar o compartimento
            if (selected.getQuantity() <= 0) {
                player.getHotbar().setItem(player.getSelectedSlot(), null);
            }
            voxelWorld.rebuildDirtyChunks(physicsSpace);
            playerAppState.refreshPhysics();
        });
    }

    /**
     * Larga 1 unidade do item selecionado na hotbar à frente do jogador (tecla Q).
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

        throwInFront(dropped);
    }

    /** Atira o item para a frente do jogador. */
    private void throwInFront(Item item) {
        Vector3f spawnPos = cam.getLocation().add(cam.getDirection().mult(0.8f));
        Vector3f velocity = cam.getDirection().normalize().mult(5f);
        velocity.y = Math.max(velocity.y, 1.5f);
        spawnDrop(item, spawnPos, velocity, 0f);
    }

    /** Põe um item no chão; age > 0 quando vem do save. Com o limite atingido, o mais antigo sai. */
    private void spawnDrop(Item item, Vector3f pos, Vector3f initialVelocity, float age) {
        if (dropsNode == null || item == null) return;
        DroppedItem drop = droppedItems.spawn(item, new Vec3(pos.x, pos.y, pos.z),
                new Vec3(initialVelocity.x, initialVelocity.y, initialVelocity.z), age);
        Spatial visual = dropVisuals.create(item);
        visual.setLocalTranslation(pos);
        dropsNode.attachChild(visual);
        dropVisualsByItem.put(drop, visual);
    }

    /** Um item saiu do chão (expirou, foi apanhado, juntado ou substituído): tira o visual da cena. */
    private void removeDropVisual(DroppedItem drop) {
        Spatial visual = dropVisualsByItem.remove(drop);
        if (visual != null) visual.removeFromParent();
    }

    /** Avança os itens no chão e copia a posição e a rotação de cada um para o seu visual. */
    private void updateDroppedItems(float tpf) {
        if (droppedItems.getDrops().isEmpty() || playerAppState == null || playerAppState.getPlayer() == null) return;
        Player player = playerAppState.getPlayer();
        Vector3f pp = playerAppState.getPosition();
        Vec3 playerPos = new Vec3(pp.x, pp.y + 0.9f, pp.z);
        droppedItems.update(tpf, dropTerrain, playerPos, player::collectItem);

        for (Map.Entry<DroppedItem, Spatial> entry : dropVisualsByItem.entrySet()) {
            DroppedItem drop = entry.getKey();
            Vec3 p = drop.getPosition();
            entry.getValue().setLocalTranslation(p.x, p.y, p.z);
            entry.getValue().setLocalRotation(dropRotation.fromAngles(0f, drop.getYaw(), 0f));
        }
    }

    /** O terreno visto pelo DroppedItemManager. */
    private final DroppedItemManager.Terrain dropTerrain = new DroppedItemManager.Terrain() {
        @Override
        public boolean isColumnLoaded(int x, int z) {
            return voxelWorld.isColumnLoaded(x, z);
        }

        @Override
        public boolean hasBlock(int x, int y, int z) {
            return voxelWorld.getBlock(x, y, z) != VoxelPalette.AIR_ID;
        }
    };

    private void handleBucketInteraction(Player player, BucketItem bucket) {
        if (bucket.getContent() == BucketItem.Content.EMPTY) {
            voxelWorld.pickFirstLiquid(cam, BREAK_REACH).ifPresent(cell -> fillBucket(player, bucket, cell));
        } else {
            voxelWorld.pickPlaceTarget(cam, BREAK_REACH).ifPresent(cell -> emptyBucket(player, bucket, cell));
        }
    }

    /** Apanha o líquido da célula e troca um balde vazio por um cheio. */
    private void fillBucket(Player player, BucketItem bucket, BlockPos cell) {
        BucketItem.Content content = BucketItem.Content.fromBlockId(voxelWorld.getBlock(cell.x(), cell.y(), cell.z()));
        if (content == BucketItem.Content.EMPTY || !voxelWorld.takeLiquidAt(cell.x(), cell.y(), cell.z())) return;

        voxelWorld.applyGravity(cell.x(), cell.y() + 1, cell.z()); // areia por cima do líquido cai
        voxelWorld.rebuildDirtyChunks(physicsSpace);
        playerAppState.refreshPhysics();

        bucket.addQuantity(-1);
        BucketItem filledBucket = new BucketItem(content);
        if (bucket.getQuantity() <= 0) {
            player.getHotbar().setItem(player.getSelectedSlot(), filledBucket);
        } else if (!player.collectItem(filledBucket)) {
            throwInFront(filledBucket); // inventário cheio: o balde cai no chão em vez de desaparecer
        }
    }

    /** Despeja o líquido do balde na célula, só se for ar (não substitui outro líquido). */
    private void emptyBucket(Player player, BucketItem bucket, BlockPos cell) {
        if (overlapsPlayer(cell.x(), cell.y(), cell.z())) return; // não despeja em cima do jogador
        if (voxelWorld.getBlock(cell.x(), cell.y(), cell.z()) != VoxelPalette.AIR_ID) return;
        if (!voxelWorld.placeAt(cell.x(), cell.y(), cell.z(), (byte) bucket.getContent().getBlockId())) return;

        voxelWorld.rebuildDirtyChunks(physicsSpace);
        playerAppState.refreshPhysics();
        player.getHotbar().setItem(player.getSelectedSlot(), new BucketItem(BucketItem.Content.EMPTY));
    }

    /**
     * Se o jogador apontar para a lava com um item selecionado, queima 1 unidade por interação.
     * @return true se a interação foi consumida pela lava.
     */
    private boolean tryBurnItemInLava(Player player, Item selected) {
        if (lavaBurnCooldown > 0f) return false;
        var liquidHit = voxelWorld.pickFirstLiquid(cam, BREAK_REACH);
        if (liquidHit.isEmpty()) return false;

        var cell = liquidHit.get();
        if (voxelWorld.getBlock(cell.x(), cell.y(), cell.z()) != VoxelPalette.LAVA_ID) return false; // só a lava queima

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
     * Impede que o jogador coloque um bloco (ou despeje um líquido) dentro do
     * próprio corpo. Usa a mesma caixa de colisão da física do jogador.
     */
    private boolean overlapsPlayer(int bx, int by, int bz) {
        return playerAppState != null && playerAppState.overlapsBlock(bx, by, bz);
    }

    @Override
    protected void cleanup(Application app) {
        droppedItems.clear();
        dropVisualsByItem.clear();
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

    /**
     * Diz se uma personagem com os pés nesta posição está dentro de lava (pés ou corpo).
     *
     * @param x x dos pés
     * @param y y dos pés
     * @param z z dos pés
     * @return true se houver lava nos pés ou no corpo
     */
    public boolean isInLava(float x, float y, float z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        return getBlockAt(bx, (int) Math.floor(y + 0.2f), bz) == VoxelPalette.LAVA_ID
                || getBlockAt(bx, (int) Math.floor(y + 1.0f), bz) == VoxelPalette.LAVA_ID;
    }

    /**
     * Devolve o bloco numa posição.
     *
     * @param x coordenada x do bloco
     * @param y coordenada y do bloco
     * @param z coordenada z do bloco
     * @return id do bloco (ar se o mundo ainda não existir)
     */
    public byte getBlockAt(int x, int y, int z) {
        if (voxelWorld == null)
            return VoxelPalette.AIR_ID;
        return voxelWorld.getBlock(x, y, z);
    }
}
