package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.light.PointLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;

import jogo.WorldConfig;
import jogo.gameobject.character.Player;
import jogo.voxel.VoxelWorld;

public class PlayerAppState extends BaseAppState {

    private final Node rootNode;
    private final AssetManager assetManager;
    private final Camera cam;
    private final InputAppState input;
    private final PhysicsSpace physicsSpace;
    private final WorldAppState world;
    private Node playerNode;
    private PlayerCharacterControl characterControl;
    private final Player player;

    // view angles
    private float yaw = 0f;
    private float pitch = 0f;

    // tuning
    private float moveSpeed = 4.5f; // m/s
    private float sprintMultiplier = 1.5f;
    private float mouseSensitivity = 30f; // degrees per mouse analog unit
    private float eyeHeight = 1.7f;

    private static final float JUMP_COOLDOWN_TIME = 0.20f; // Evitar o double jump
    private float jumpCooldownTimer = 0f; // Temporizador para o cooldown do salto
    private static final float MAX_VERTICAL_SPEED_TO_JUMP = 2.4f; // Velocidade vertical para o jogador poder saltar
    private final Vector3f velocidadeTmp = new Vector3f(); // Vetor para ler a velocidade do jogador

    private static final Vector3f GRAVITY_GROUND = new Vector3f(0, -28f, 0); // ADICIONADO: gravidade em terra estilo Minecraft (~1.25 blocos de salto, ~0.6s no ar)
    private static final Vector3f GRAVITY_WATER = new Vector3f(0, -12f, 0); // ADICIONADO: gravidade na água (mesmo valor que já era usado)
    private static final float JUMP_FORCE = 670f; // ADICIONADO: impulso do salto em terra (8.4 m/s * 80 kg), antes era 540

    // Flutuar em líquidos (manter espaço)
    private static final float FLOAT_DEPTH = 1.3f;      // profundidade dos pés a flutuar: a cabeça fica de fora
    private static final float FLOAT_MARGIN = 0.15f;    // folga para continuar a flutuar à superfície
    private static final float FLOAT_MAX_SPEED = 3f;    // velocidade de subida (m/s)
    private static final float FLOAT_CLIMB_SPEED = 5f;  // subida contra a margem, para conseguir sair do líquido

    private static final float PLAYER_MASS = 80f;          // massa do PlayerCharacterControl
    private static final float KNOCKBACK_DURATION = 0.25f; // segundos
    private float knockbackTimer = 0f;
    private final Vector3f knockbackVel = new Vector3f();

    private Vector3f spawnPosition = new Vector3f(25.5f, 12f, 25.5f);
    private PointLight playerLight;
    private boolean wasInWater = false;

    public PlayerAppState(Node rootNode, AssetManager assetManager, Camera cam, InputAppState input, PhysicsSpace physicsSpace, WorldAppState world, Player player) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.cam = cam;
        this.input = input;
        this.physicsSpace = physicsSpace;
        this.world = world;
        this.player = player != null ? player : new Player();
        if (world != null) {
            world.registerPlayerAppState(this);
        }
    }

    public PlayerAppState(Node rootNode, AssetManager assetManager, Camera cam, InputAppState input, PhysicsSpace physicsSpace, WorldAppState world) {
        this(rootNode, assetManager, cam, input, physicsSpace, world, new Player());
    }

    public Player getPlayer() {
        return player;
    }

    private Vector3f loadedPosition; // posição vinda do save (null = usar spawn)

    /** Chamar antes de anexar o estado, para começar onde o jogador estava no save. */
    public void setLoadedState(Vector3f pos, float yaw, float pitch) {
        this.loadedPosition = pos;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public Vector3f getPosition() {
        return playerNode != null ? playerNode.getWorldTranslation().clone() : spawnPosition.clone();
    }

    public float getYaw() { return yaw; }
    public float getPitch() { return pitch; }

    @Override
    protected void initialize(Application app) {
        if (world != null) {
            if (loadedPosition != null) {
                // O mundo é infinito: carrega o terreno à volta da posição guardada para não cair no vazio
                world.preloadAround(loadedPosition);
            } else {
                spawnPosition = world.getRecommendedSpawnPosition();
            }
        }

        // Repõe a cor do céu depois de as colunas iniciais do mundo estarem carregadas
        app.getViewPort().setBackgroundColor(new ColorRGBA(0.5f, 0.7f, 1.0f, 1f));

        playerNode = new Node("Player");
        rootNode.attachChild(playerNode);

        // BetterCharacterControl(radius, height, mass)
        characterControl = new PlayerCharacterControl(0.3f, 1.8f, PLAYER_MASS); // ALTERADO: caixa 0.6 x 1.8 x 0.6 (como o Minecraft) em vez da cápsula de raio 0.42
        characterControl.setJumpForce(new Vector3f(0, JUMP_FORCE, 0)); // ALTERADO: usa a constante JUMP_FORCE em vez de 540
        characterControl.getRigidBody().setFriction(0f); // ADICIONADO: sem atrito, o jogador não fica colado às paredes dos blocos
        playerNode.addControl(characterControl);
        physicsSpace.add(characterControl);
        characterControl.setGravity(GRAVITY_GROUND); // ALTERADO: usa GRAVITY_GROUND (-28) em vez de -20, para ser igual à gravidade ao sair da água

        playerLight = new PointLight();
        playerLight.setColor(new ColorRGBA(0.6f, 0.55f, 0.5f, 1f));
        playerLight.setRadius(12f);
        //rootNode.addLight(playerLight);

        if (loadedPosition != null) {
            characterControl.warp(loadedPosition);
            playerNode.setLocalTranslation(loadedPosition); // a câmara usa já esta posição neste frame
            loadedPosition = null;
        } else {
            respawn();
        }

        cam.setFrustumPerspective(60f, (float) cam.getWidth() / cam.getHeight(), 0.05f,
                WorldConfig.Terrain.RENDER_DISTANCE * 16f + 16f);
        applyViewToCamera();
    }

    @Override
    public void update(float tpf) {
        // Lava: queima mesmo com o inventário aberto. Antes do respawn, para não queimar quem acabou de renascer
        if (player != null && world != null) {
            Vector3f feet = playerNode.getWorldTranslation();
            player.updateLavaDamage(world.isInLava(feet.x, feet.y, feet.z), tpf);
        }

        // Morreu: faz respawn (resetHealth volta a pô-lo vivo, por isso só acontece uma vez)
        if (player != null && player.isDead()) {
            if (world != null) spawnPosition = world.getRecommendedSpawnPosition();
            respawn();
            player.resetHealth();
            System.out.println("[Player] Respawn | Vida: " + player.getHealth());

            // Morte reinicia tudo: volta ao Dia 1 e remove os zombies
            DayNightAppState dayNight = getState(DayNightAppState.class);
            if (dayNight != null) dayNight.reset();
            NpcAppState npcState = getState(NpcAppState.class);
            if (npcState != null) npcState.resetEnemies();
            System.out.println("[Jogo] Morreste - de volta ao Dia 1");
        }

        if (input.consumeRespawnRequested()) {
            if (world != null) spawnPosition = world.getRecommendedSpawnPosition();
            respawn();
        }

        if (!input.isMouseCaptured()) {
            characterControl.setWalkDirection(Vector3f.ZERO);
            characterControl.stopFloating();
            if (playerLight != null) playerLight.setPosition(playerNode.getWorldTranslation().add(0, eyeHeight, 0));
            applyViewToCamera();
            return;
        }

        // Seleção da hotbar (teclas 1-9 e scroll do rato)
        int requestedSlot = input.consumeRequestedHotbarSlot();
        if (requestedSlot >= 0) {
            player.setSelectedSlot(requestedSlot);
        }
        int scrollDelta = input.consumeHotbarScrollDelta();
        if (scrollDelta != 0) {
            player.setSelectedSlot(player.getSelectedSlot() + scrollDelta);
        }

        Vector2f md = input.consumeMouseDelta();
        if (md.lengthSquared() != 0f) {
            float degX = md.x * mouseSensitivity;
            float degY = md.y * mouseSensitivity;
            yaw -= degX * FastMath.DEG_TO_RAD;
            pitch += degY * FastMath.DEG_TO_RAD;
            pitch = FastMath.clamp(pitch, -FastMath.HALF_PI * 0.99f, FastMath.HALF_PI * 0.99f);
        }

        // 1. Verifica se o jogador está dentro ou à superfície da água (apenas pés e corpo)
        Vector3f pos = playerNode.getWorldTranslation();
        int bx = (int) Math.floor(pos.x);
        int byFeet = (int) Math.floor(pos.y + 0.2f);
        int byBody = (int) Math.floor(pos.y + 1.0f);
        int bz = (int) Math.floor(pos.z);

        boolean inWater = false;
        byte blockFeet = 0, blockBody = 0;
        if (world != null) {
            blockFeet = world.getBlockAt(bx, byFeet, bz);
            blockBody = world.getBlockAt(bx, byBody, bz);
            inWater = (blockFeet == jogo.voxel.VoxelPalette.WATER_ID
                    || blockBody == jogo.voxel.VoxelPalette.WATER_ID);
        }

        // 2. Gravidade mais natural na água (-12f em vez de -4f, para afundar logo ao entrar)
        if (inWater != wasInWater) {
            characterControl.setGravity(inWater ? GRAVITY_WATER : GRAVITY_GROUND); // ALTERADO: substitui o if/else (-12 / -24) pelas constantes de gravidade
            wasInWater = inWater;
        }

        // 3. Movimento horizontal
        Vector3f wish = input.getMovementXZ();
        Vector3f dir = Vector3f.ZERO;
        if (wish.lengthSquared() > 0f) {
            dir = computeWorldMove(wish).normalizeLocal();
        }
        float speed = inWater ? (moveSpeed * 0.65f) : (moveSpeed * (input.isSprinting() ? sprintMultiplier : 1f));
        characterControl.setWalkDirection(dir.mult(speed));

        // Knockback: começa quando o inimigo acerta
        if (player.consumeKnockback()) {
            knockbackVel.set(player.getKnockbackDirX(), 0f, player.getKnockbackDirZ()).multLocal(player.getKnockbackHorizontal());
            knockbackTimer = KNOCKBACK_DURATION;
            if (characterControl.isOnGround()) {
                // impulso = massa * velocidade vertical
                characterControl.setJumpForce(new Vector3f(0, player.getKnockbackVertical() * PLAYER_MASS, 0));
                characterControl.jump();
            }
        }
        // Enquanto dura, substitui o movimento do jogador
        if (knockbackTimer > 0f) {
            knockbackTimer -= tpf;
            characterControl.setWalkDirection(knockbackVel);
        }

        // 4. Flutuar / Salto
        if (!updateFloating(pos, dir)) {
            updateJump(tpf, inWater);
        }

        applyViewToCamera();

        if (player != null && playerNode != null) {Vector3f p = playerNode.getWorldTranslation(); player.setPosition(p.x, p.y, p.z);}
        if (playerLight != null) playerLight.setPosition(playerNode.getWorldTranslation().add(0, eyeHeight, 0));
    }

    /**
     * Com o espaço premido dentro de um líquido, sobe e fica a flutuar à superfície.
     * Em líquido raso não flutua: o espaço continua a saltar.
     * @return true se está a flutuar.
     */
    private boolean updateFloating(Vector3f feet, Vector3f moveDir) {
        float depth = input.isJumpHeld() ? liquidDepth(feet) : 0f;
        boolean climbing = depth > 0f && isBlockedAhead(feet, moveDir);
        if (!climbing && depth <= FLOAT_DEPTH - FLOAT_MARGIN) {
            characterControl.stopFloating();
            return false;
        }
        // Abranda ao aproximar-se da superfície, para parar lá em vez de saltitar
        float speed = climbing ? FLOAT_CLIMB_SPEED
                : FastMath.clamp((depth - FLOAT_DEPTH) * 4f, -FLOAT_MAX_SPEED, FLOAT_MAX_SPEED);
        characterControl.startFloating(speed);
        input.consumeJumpRequested(); // não guarda um salto para quando sair do líquido
        return true;
    }

    /** Distância dos pés à superfície do líquido (0 = fora de líquidos). Só conta alguns blocos para cima. */
    private float liquidDepth(Vector3f feet) {
        VoxelWorld voxels = world != null ? world.getVoxelWorld() : null;
        if (voxels == null) return 0f;
        int x = (int) Math.floor(feet.x);
        int z = (int) Math.floor(feet.z);
        int bottom = (int) Math.floor(feet.y + 0.2f);
        int top = bottom;
        while (top < bottom + 4 && voxels.getBlockType(x, top, z).isLiquid()) top++;
        return top == bottom ? 0f : top - feet.y;
    }

    /** Há um bloco sólido encostado ao jogador na direção em que ele anda? */
    private boolean isBlockedAhead(Vector3f feet, Vector3f moveDir) {
        if (moveDir.lengthSquared() == 0f) return false;
        VoxelWorld voxels = world.getVoxelWorld();
        int x = (int) Math.floor(feet.x + moveDir.x * 0.5f);
        int z = (int) Math.floor(feet.z + moveDir.z * 0.5f);
        return voxels.getBlockType(x, (int) Math.floor(feet.y + 0.2f), z).isSolid()
                || voxels.getBlockType(x, (int) Math.floor(feet.y + 1.0f), z).isSolid();
    }

    private void updateJump(float tpf, boolean inWater) {
        jumpCooldownTimer = Math.max(0f, jumpCooldownTimer - tpf);

        if (inWater) {
            characterControl.getVelocity(velocidadeTmp);
            // Permite nadar para cima com impulsos controlados sem acumulação exponencial de velocidade
            if (jumpCooldownTimer <= 0f
                    && (input.consumeJumpRequested() || input.isJumpHeld())
                    && velocidadeTmp.y <= MAX_VERTICAL_SPEED_TO_JUMP) {
                characterControl.setJumpForce(new Vector3f(0, 500f, 0));
                characterControl.jump();
                jumpCooldownTimer = 0.25f; // Cooldown entre impulsos na água
            }
        } else {
            characterControl.getVelocity(velocidadeTmp);
            boolean canJump = jumpCooldownTimer <= 0f
                    && characterControl.isOnGround()
                    && velocidadeTmp.y <= MAX_VERTICAL_SPEED_TO_JUMP;

            if (canJump && (input.consumeJumpRequested() || input.isJumpHeld())) {
                characterControl.setJumpForce(new Vector3f(0, JUMP_FORCE, 0)); // ALTERADO: usa a constante JUMP_FORCE em vez de 540
                characterControl.jump();
                jumpCooldownTimer = JUMP_COOLDOWN_TIME;
            }
        }
    }

    private void respawn() {
        characterControl.setWalkDirection(Vector3f.ZERO);
        characterControl.warp(spawnPosition);
        if (characterControl.getRigidBody() != null) {
            // zera a velocidade para não continuar a cair se renascer do void
            characterControl.getRigidBody().setLinearVelocity(Vector3f.ZERO);
        }
        this.yaw = 0f;
        this.pitch = -1.4f;
        applyViewToCamera();
    }

    private Vector3f computeWorldMove(Vector3f inputXZ) {
        Vector3f forward = new Vector3f(-FastMath.sin(yaw), 0, -FastMath.cos(yaw));
        Vector3f right = new Vector3f(FastMath.cos(yaw), 0, -FastMath.sin(yaw));
        return right.mult(inputXZ.x).addLocal(forward.mult(-inputXZ.z));
    }

    private void applyViewToCamera() {
        Vector3f loc = playerNode.getWorldTranslation().add(0, eyeHeight, 0);
        cam.setLocation(loc);
        float cosPitch = FastMath.cos(pitch);
        Vector3f direction = new Vector3f(
                -FastMath.sin(yaw) * cosPitch,
                FastMath.sin(pitch),
                -FastMath.cos(yaw) * cosPitch);
        cam.lookAtDirection(direction, Vector3f.UNIT_Y);
    }

    @Override
    protected void cleanup(Application app) {
        if (playerNode != null) {
            if (characterControl != null) {
                physicsSpace.remove(characterControl);
                playerNode.removeControl(characterControl);
                characterControl = null;
            }
            playerNode.removeFromParent();
            playerNode = null;
        }
        if (playerLight != null) {
            rootNode.removeLight(playerLight);
            playerLight = null;
        }
    }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }

    public void refreshPhysics() {
        if (characterControl != null) {
            physicsSpace.remove(characterControl);
            physicsSpace.add(characterControl);
            characterControl.setGravity(wasInWater ? GRAVITY_WATER : GRAVITY_GROUND); // ADICIONADO: ao re-adicionar, o corpo herdava a gravidade do PhysicsSpace (-9.81) e o salto ficava "lunar"; repõe a gravidade do jogador
        }
    }
}