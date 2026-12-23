package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.math.FastMath;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;

import jogo.config.WorldConfig;

import static jogo.config.PlayerConfig.Movement.*;
import static jogo.config.PlayerConfig.Physics.*;
import jogo.gameobject.character.Player;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;

/**
 * Controla o jogador em jogo: corpo físico (Bullet), movimento, salto, natação, câmara,
 * knockback, dano da lava e renascimento.
 */
public class PlayerAppState extends BaseAppState {

    // Impulsos do salto, criados uma só vez (o setJumpForce copia os valores, não guarda a referência)
    private static final Vector3f JUMP_IMPULSE_GROUND = new Vector3f(0, JUMP_FORCE, 0);
    private static final Vector3f JUMP_IMPULSE_WATER = new Vector3f(0, WATER_JUMP_FORCE, 0);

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
    private float moveSpeed = MOVE_SPEED;
    private float sprintMultiplier = SPRINT_MULTIPLIER;
    private float mouseSensitivity = MOUSE_SENSITIVITY;
    private float eyeHeight = EYE_HEIGHT;

    private float jumpCooldownTimer = 0f; // Temporizador para o cooldown do salto
    private final Vector3f velocidadeTmp = new Vector3f(); // Vetor para ler a velocidade do jogador

    private float knockbackTimer = 0f;
    private final Vector3f knockbackVel = new Vector3f();

    private Vector3f spawnPosition = new Vector3f(25.5f, 12f, 25.5f);
    private boolean wasInWater = false;

    /**
     * Cria o AppState do jogador e regista-o no mundo.
     *
     * @param rootNode nó da cena onde fica o nó do jogador
     * @param assetManager gestor de assets do jME
     * @param cam câmara (segue os olhos do jogador)
     * @param input pedidos do teclado e do rato
     * @param physicsSpace espaço físico onde fica o corpo do jogador
     * @param world mundo voxel (pode ser null nos testes)
     * @param player jogador a controlar (se for null, cria-se um novo)
     */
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

    /**
     * Cria o AppState com um jogador novo.
     *
     * @param rootNode nó da cena onde fica o nó do jogador
     * @param assetManager gestor de assets do jME
     * @param cam câmara (segue os olhos do jogador)
     * @param input pedidos do teclado e do rato
     * @param physicsSpace espaço físico onde fica o corpo do jogador
     * @param world mundo voxel
     */
    public PlayerAppState(Node rootNode, AssetManager assetManager, Camera cam, InputAppState input, PhysicsSpace physicsSpace, WorldAppState world) {
        this(rootNode, assetManager, cam, input, physicsSpace, world, new Player());
    }

    /**
     * Devolve o jogador controlado.
     *
     * @return o jogador (lógica sem jME: vida, inventário, ...)
     */
    public Player getPlayer() {
        return player;
    }

    private Vector3f loadedPosition; // posição vinda do save (null = usar spawn)

    /**
     * Chamar antes de anexar o estado, para começar onde o jogador estava no save.
     *
     * @param pos posição dos pés guardada
     * @param yaw rotação horizontal da câmara guardada
     * @param pitch rotação vertical da câmara guardada
     */
    public void setLoadedState(Vector3f pos, float yaw, float pitch) {
        this.loadedPosition = pos;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    /**
     * Devolve a posição dos pés do jogador.
     *
     * @return cópia da posição (o spawn, se o corpo ainda não existir)
     */
    public Vector3f getPosition() {
        return playerNode != null ? playerNode.getWorldTranslation().clone() : spawnPosition.clone();
    }

    /**
     * Devolve a rotação horizontal da câmara.
     *
     * @return yaw em radianos
     */
    public float getYaw() { return yaw; }

    /**
     * Devolve a rotação vertical da câmara.
     *
     * @return pitch em radianos
     */
    public float getPitch() { return pitch; }

    /**
     * Diz se o bloco [bx..bx+1]x[by..by+1]x[bz..bz+1] interseta a caixa de colisão do jogador
     * (para não se poder colocar um bloco onde o jogador está).
     *
     * @param bx x do bloco
     * @param by y do bloco
     * @param bz z do bloco
     * @return true se o bloco ocupa espaço do jogador
     */
    public boolean overlapsBlock(int bx, int by, int bz) {
        Vector3f feet = getPosition();
        float e = 0.001f; // tocar numa face não conta como sobreposição
        return feet.x + PLAYER_HALF_WIDTH - e > bx && feet.x - PLAYER_HALF_WIDTH + e < bx + 1f
            && feet.y + PLAYER_HEIGHT     - e > by && feet.y                     + e < by + 1f
            && feet.z + PLAYER_HALF_WIDTH - e > bz && feet.z - PLAYER_HALF_WIDTH + e < bz + 1f;
    }

    /** Vetor de gravidade do jogador (novo a cada chamada: as constantes são float e não podem ser alteradas). */
    private static Vector3f gravity(boolean inWater) {
        return new Vector3f(0, inWater ? GRAVITY_WATER_Y : GRAVITY_GROUND_Y, 0);
    }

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

        playerNode = new Node("Player");
        rootNode.attachChild(playerNode);

        // BetterCharacterControl(radius, height, mass)
        characterControl = new PlayerCharacterControl(PLAYER_HALF_WIDTH, PLAYER_HEIGHT, PLAYER_MASS); // caixa 0.6 x 1.8 x 0.6 (como o Minecraft)
        characterControl.setJumpForce(JUMP_IMPULSE_GROUND);
        characterControl.getRigidBody().setFriction(0f); // ADICIONADO: sem atrito, o jogador não fica colado às paredes dos blocos
        playerNode.addControl(characterControl);
        physicsSpace.add(characterControl);
        characterControl.setGravity(gravity(false)); // ALTERADO: usa GRAVITY_GROUND_Y (-28) em vez de -20, para ser igual à gravidade ao sair da água

        if (loadedPosition != null) {
            characterControl.warp(loadedPosition);
            playerNode.setLocalTranslation(loadedPosition); // a câmara usa já esta posição neste frame
            loadedPosition = null;
        } else {
            respawn();
        }

        cam.setFrustumPerspective(60f, (float) cam.getWidth() / cam.getHeight(), 0.05f,
                WorldConfig.World.RENDER_DISTANCE * 16f + 16f);
        applyViewToCamera();
    }

    @Override
    public void update(float tpf) {
        updateLavaDamage(tpf);
        respawnIfDead();
        if (input.consumeRespawnRequested()) {
            if (world != null) spawnPosition = world.getRecommendedSpawnPosition();
            respawn();
        }

        if (!input.isMouseCaptured()) {
            // Janela aberta: o jogador fica parado e só a câmara acompanha
            characterControl.setWalkDirection(Vector3f.ZERO);
            characterControl.stopFloating();
            applyViewToCamera();
            return;
        }

        updateHotbarSelection();
        updateLook();

        Vector3f pos = playerNode.getWorldTranslation();
        boolean inWater = isInWater(pos);
        updateWaterGravity(inWater);
        Vector3f dir = updateWalk(inWater);
        updateKnockback(tpf);
        if (!updateFloating(pos, dir)) {
            updateJump(tpf, inWater);
        }

        applyViewToCamera();
        if (player != null && playerNode != null) {
            Vector3f p = playerNode.getWorldTranslation();
            player.setPosition(p.x, p.y, p.z);
        }
    }

    /** Lava: queima mesmo com o inventário aberto. Antes do respawn, para não queimar quem acabou de renascer. */
    private void updateLavaDamage(float tpf) {
        if (player != null && world != null) {
            Vector3f feet = playerNode.getWorldTranslation();
            player.updateLavaDamage(world.isInLava(feet.x, feet.y, feet.z), tpf);
        }
    }

    /** Morreu: faz respawn (resetHealth volta a pô-lo vivo, por isso só acontece uma vez). */
    private void respawnIfDead() {
        if (player == null || !player.isDead()) return;
        if (world != null) spawnPosition = world.getRecommendedSpawnPosition();
        respawn();
        player.resetHealth();
        System.out.println("[Player] Respawn | Vida: " + player.getHealth());

        // Morte reinicia tudo: volta ao Dia 1 e remove os zombies.
        // O dia é lido antes do reset, para a pontuação ficar com o dia a que o jogador chegou.
        DayNightAppState dayNight = getState(DayNightAppState.class);
        int dayReached = dayNight != null ? dayNight.getDay() : 1;
        if (dayNight != null) dayNight.reset();
        NpcAppState npcState = getState(NpcAppState.class);
        if (npcState != null) npcState.resetEnemies(dayReached);
        System.out.println("[Jogo] Morreste - de volta ao Dia 1");
    }

    /** Seleção da hotbar (teclas 1-9 e scroll do rato). */
    private void updateHotbarSelection() {
        int requestedSlot = input.consumeRequestedHotbarSlot();
        if (requestedSlot >= 0) {
            player.setSelectedSlot(requestedSlot);
        }
        int scrollDelta = input.consumeHotbarScrollDelta();
        if (scrollDelta != 0) {
            player.setSelectedSlot(player.getSelectedSlot() + scrollDelta);
        }
    }

    /** Roda a vista com o movimento do rato (o pitch fica limitado para não dar a volta). */
    private void updateLook() {
        Vector2f md = input.consumeMouseDelta();
        if (md.lengthSquared() != 0f) {
            float degX = md.x * mouseSensitivity;
            float degY = md.y * mouseSensitivity;
            yaw -= degX * FastMath.DEG_TO_RAD;
            pitch += degY * FastMath.DEG_TO_RAD;
            pitch = FastMath.clamp(pitch, -FastMath.HALF_PI * 0.99f, FastMath.HALF_PI * 0.99f);
        }
    }

    /** O jogador está dentro ou à superfície da água (conta só os pés e o corpo)? */
    private boolean isInWater(Vector3f pos) {
        if (world == null) return false;
        int bx = (int) Math.floor(pos.x);
        int bz = (int) Math.floor(pos.z);
        return world.getBlockAt(bx, (int) Math.floor(pos.y + 0.2f), bz) == VoxelPalette.WATER_ID
                || world.getBlockAt(bx, (int) Math.floor(pos.y + 1.0f), bz) == VoxelPalette.WATER_ID;
    }

    /** Gravidade mais fraca na água (para afundar devagar), trocada só quando se entra ou sai. */
    private void updateWaterGravity(boolean inWater) {
        if (inWater != wasInWater) {
            characterControl.setGravity(gravity(inWater));
            wasInWater = inWater;
        }
    }

    /**
     * Movimento horizontal: mais lento na água, mais rápido a correr.
     * @return a direção de movimento normalizada (ZERO se parado)
     */
    private Vector3f updateWalk(boolean inWater) {
        Vector3f wish = input.getMovementXZ();
        Vector3f dir = Vector3f.ZERO;
        if (wish.lengthSquared() > 0f) {
            dir = computeWorldMove(wish).normalizeLocal();
        }
        float speed = inWater ? (moveSpeed * 0.65f) : (moveSpeed * (input.isSprinting() ? sprintMultiplier : 1f));
        characterControl.setWalkDirection(dir.mult(speed));
        return dir;
    }

    /** Knockback: começa quando o inimigo acerta e, enquanto dura, substitui o movimento do jogador. */
    private void updateKnockback(float tpf) {
        if (player.consumeKnockback()) {
            knockbackVel.set(player.getKnockbackDirX(), 0f, player.getKnockbackDirZ()).multLocal(player.getKnockbackHorizontal());
            knockbackTimer = KNOCKBACK_DURATION;
            if (characterControl.isOnGround()) {
                // impulso = massa * velocidade vertical
                characterControl.setJumpForce(new Vector3f(0, player.getKnockbackVertical() * PLAYER_MASS, 0));
                characterControl.jump();
            }
        }
        if (knockbackTimer > 0f) {
            knockbackTimer -= tpf;
            characterControl.setWalkDirection(knockbackVel);
        }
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
                characterControl.setJumpForce(JUMP_IMPULSE_WATER);
                characterControl.jump();
                jumpCooldownTimer = 0.25f; // Cooldown entre impulsos na água
            }
        } else {
            characterControl.getVelocity(velocidadeTmp);
            boolean canJump = jumpCooldownTimer <= 0f
                    && characterControl.isOnGround()
                    && velocidadeTmp.y <= MAX_VERTICAL_SPEED_TO_JUMP;

            if (canJump && (input.consumeJumpRequested() || input.isJumpHeld())) {
                characterControl.setJumpForce(JUMP_IMPULSE_GROUND);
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
        // Cancela o knockback em curso (e o pendente) para não ser empurrado ao renascer
        knockbackTimer = 0f;
        knockbackVel.set(Vector3f.ZERO);
        if (player != null) player.consumeKnockback();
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
    }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }

    /**
     * Volta a pôr o corpo do jogador no espaço físico depois de os blocos à volta mudarem
     * (partir, colocar, fornalhas), para o Bullet ver as novas colisões; repõe a gravidade do jogador.
     */
    public void refreshPhysics() {
        if (characterControl != null) {
            physicsSpace.remove(characterControl);
            physicsSpace.add(characterControl);
            characterControl.setGravity(gravity(wasInWater)); // ADICIONADO: ao re-adicionar, o corpo herdava a gravidade do PhysicsSpace (-9.81) e o salto ficava "lunar"; repõe a gravidade do jogador
        }
    }
}
