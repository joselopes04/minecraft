package jogo.gameobject.character;

import static jogo.config.MobConfig.Npc.*;

import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;

public abstract class Npc extends Character {
    private float heading; // Direção para a qual o NPC está virado, em radianos

    // Estado interno do wandering
    private float wanderCenterX = Float.NaN;
    private float wanderCenterZ = Float.NaN;
    private float wanderTargetX;
    private float wanderTargetZ;
    private float wanderTimer = 2.0f;
    private boolean isMovingWander = false;

    private float knockbackVelX = 0f;
    private float knockbackVelY = 0f;
    private float knockbackVelZ = 0f;

    private final PendingSound sound = new PendingSound();

    protected Npc(String name, int maxHealth) {
        super(name, maxHealth);
    }

    @Override
    protected void onDeath() {
        isMovingWander = false;
        sound.clear();
    }

    //Atualiza a IA do NPC 
    public abstract void updateAI(float tpf, Character player, WorldQuery world);

    // Escolhe o alvo do NPC (chamado antes de updateAI). Por omissão não faz nada:
    // cada subclasse com alvos (cão, villager, zombie) faz @Override.
    public void chooseTarget(NpcQuery npcs, Character player) {}

    // Caminho do modelo 3D do NPC (usado pelo RenderAppState)
    public abstract String getModelPath();

    /**
     * Tipo deste NPC, guardado no save e usado para o recriar com {@link NpcKind#create()}.
     * É abstrato para que cada NPC novo seja obrigado a indicar o seu tipo.
     *
     * @return o tipo deste NPC
     */
    public abstract NpcKind getKind();

    // Caminho do som a tocar neste frame, ou null se não houver (usado pelo RenderAppState); limpa-o.
    public String consumeSoundPath() {
        return isDead() ? null : sound.consume();
    }

    // Marca um som para tocar no próximo frame (substitui o que estiver pendente)
    protected void playSound(String path) { sound.set(path); }

    // Marca um som só se não houver outro pendente
    protected void playSoundIfQuiet(String path) { sound.setIfEmpty(path); }

    // Distância horizontal (no plano XZ) até outra personagem
    protected float distanceXZ(Character other) {
        Vec3 tp = other.getPosition();
        float dx = tp.x - position.x;
        float dz = tp.z - position.z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    // Dá um passo em linha reta na direção do alvo, sem o ultrapassar (distance tem de ser maior que 0)
    protected void chase(Character target, float distance, float speed, float tpf, WorldQuery world) {
        Vec3 tp = target.getPosition();
        float step = Math.min(speed * tpf, distance);
        moveTowards((tp.x - position.x) / distance, (tp.z - position.z) / distance, step, DEFAULT_MAX_JUMP, world);
    }

    // Obtém a direção para a qual o NPC está virado
    public float getHeading() { return heading; }

    // Define a direção para a qual o NPC está virado
    protected void setHeading(float heading) { this.heading = heading; }

    // Define o centro do wandering
    protected void setWanderCenter(float x, float z) {
        this.wanderCenterX = x;
        this.wanderCenterZ = z;
    }

    // Reinicia o ciclo de vaguear na posição atual do NPC.
    protected void resetWanderingHere() {
        setWanderCenter(position.x, position.z);
        isMovingWander = false;
        resetWanderTimer();
    }

    // Atualiza o comportamento de wandering do NPC
    protected boolean updateWandering(float tpf, float wanderSpeed, float wanderRadius, WorldQuery world) {
        if (Float.isNaN(wanderCenterX)) {
            setWanderCenter(position.x, position.z);
        }

        // Se o NPC estiver a mover-se para um alvo de wandering, calcula o próximo passo
        if (isMovingWander) {
            float dx = wanderTargetX - position.x;
            float dz = wanderTargetZ - position.z;
            float distanceToTarget = (float) Math.sqrt(dx * dx + dz * dz);
            float maxStep = wanderSpeed * tpf;

            if (distanceToTarget <= maxStep) {
                isMovingWander = false;
                resetWanderTimer();
            } else {
                boolean moved = moveTowards(dx / distanceToTarget, dz / distanceToTarget, maxStep, DEFAULT_MAX_JUMP, world);
                if (!moved) {
                    isMovingWander = false;
                    resetWanderTimer();
                }
            }
        } else {
            wanderTimer -= tpf;
            if (wanderTimer <= 0f) {
                pickNewWanderTarget(wanderRadius);
                isMovingWander = true;
                resetWanderTimer();
            }
        }
        return isMovingWander;
    }

    // Escolhe um novo alvo de wandering dentro do raio especificado
    private void pickNewWanderTarget(float radius) {
        float angle = (float) (Math.random() * Math.PI * 2);
        float r = (float) Math.sqrt(Math.random()) * radius;
        this.wanderTargetX = wanderCenterX + (float) Math.cos(angle) * r;
        this.wanderTargetZ = wanderCenterZ + (float) Math.sin(angle) * r;
    }

    //Reseta o ciclo de wandering 
    private void resetWanderTimer() {
        this.wanderTimer = MIN_WANDER_WAIT + (float) (Math.random() * (MAX_WANDER_WAIT - MIN_WANDER_WAIT));
    }

    // Move o NPC numa direção respeitando a altura do terreno e o limite de salto.
    protected boolean moveTowards(float dirX, float dirZ, float step, float maxJump, WorldQuery world) {
        setHeading((float) Math.atan2(dirX, dirZ));
        float nx = position.x + dirX * step;
        float nz = position.z + dirZ * step;
        int ground = world.getGroundHeight((int) Math.floor(nx), (int) Math.floor(nz));

        if (ground >= 0 && ground + 1 - position.y <= maxJump) {
            position.set(nx, ground + 1, nz);
            return true;
        }
        return false;
    }

    // Raio (no plano XZ) usado nas colisões entre NPCs
    public float getCollisionRadius() {
        return 0.4f;
    }

    // Empurra o NPC (colisões entre NPCs) sem mudar a direção para onde está virado.
    // Não empurra para dentro de paredes nem para terreno não carregado.
    public boolean pushBy(float dx, float dz, WorldQuery world) {
        float nx = position.x + dx;
        float nz = position.z + dz;
        int ground = world.getGroundHeight((int) Math.floor(nx), (int) Math.floor(nz));

        if (ground >= 0 && ground + 1 - position.y <= DEFAULT_MAX_JUMP) {
            position.x = nx;
            position.z = nz;
            // Só ajusta a altura se não estiver a meio de um knockback (no ar)
            if (knockbackVelY == 0f) {
                position.y = ground + 1;
            }
            return true;
        }
        return false;
    }

    public void hit(int damage, float dirX, float dirZ) {
        hit(damage, dirX, dirZ, 8f, 4.5f);
    }

    protected boolean updateKnockback(float tpf, WorldQuery world) {
        // Novo pedido de knockback (guardado em Character): converte em velocidades
        if (consumeKnockback()) {
            knockbackVelX = getKnockbackDirX() * getKnockbackHorizontal();
            knockbackVelZ = getKnockbackDirZ() * getKnockbackHorizontal();
            knockbackVelY = getKnockbackVertical();
        }

        boolean hasHoriz = Math.abs(knockbackVelX) > 0.05f || Math.abs(knockbackVelZ) > 0.05f;
        boolean hasVert = knockbackVelY != 0f;

        if (!hasHoriz && !hasVert) {
            knockbackVelX = 0f;
            knockbackVelZ = 0f;
            return false;
        }

        float nx = position.x + knockbackVelX * tpf;
        float nz = position.z + knockbackVelZ * tpf;
        int ground = world.getGroundHeight((int) Math.floor(nx), (int) Math.floor(nz));

        // Só avança se não bater numa parede mais alta que o salto permitido
        if (ground >= 0 && (ground + 1) - position.y <= DEFAULT_MAX_JUMP) {
            position.x = nx;
            position.z = nz;
        } else {
            // Bateu numa parede: trava o recuo horizontal
            knockbackVelX = 0f;
            knockbackVelZ = 0f;
            ground = world.getGroundHeight((int) Math.floor(position.x), (int) Math.floor(position.z));
        }

        // Gravidade e salto vertical
        knockbackVelY -= 22f * tpf;
        position.y += knockbackVelY * tpf;

        float floorY = ground >= 0 ? ground + 1 : position.y;
        if (position.y <= floorY) {
            position.y = floorY;
            knockbackVelY = 0f;
        }

        // Atrito suave (independente do FPS)
        float damping = (float) Math.exp(-10.0 * tpf);
        knockbackVelX *= damping;
        knockbackVelZ *= damping;

        return true; // Ainda está em knockback
    }
}