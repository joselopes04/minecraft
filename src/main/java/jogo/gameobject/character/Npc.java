package jogo.gameobject.character;

import static jogo.config.MobConfig.Npc.*;

import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;

/**
 * Personagem controlada pelo jogo (aliados e inimigos). Tem a lógica comum de IA:
 * vaguear, perseguir, mover-se respeitando o terreno, knockback e sons pendentes.
 */
public abstract class Npc extends Character {
    /** Direção para a qual o NPC está virado, em radianos. */
    private float heading;

    // Estado interno do wandering
    /** Centro x da zona onde vagueia (NaN até ser definido). */
    private float wanderCenterX = Float.NaN;
    /** Centro z da zona onde vagueia (NaN até ser definido). */
    private float wanderCenterZ = Float.NaN;
    /** x do destino atual do passeio. */
    private float wanderTargetX;
    /** z do destino atual do passeio. */
    private float wanderTargetZ;
    /** Segundos até escolher o próximo destino. */
    private float wanderTimer = 2.0f;
    /** true enquanto anda em direção ao destino do passeio. */
    private boolean isMovingWander = false;

    /** Velocidade x do knockback em curso (m/s). */
    private float knockbackVelX = 0f;
    /** Velocidade y do knockback em curso (m/s); 0 quando está no chão. */
    private float knockbackVelY = 0f;
    /** Velocidade z do knockback em curso (m/s). */
    private float knockbackVelZ = 0f;

    /** Som a tocar no próximo frame. */
    private final PendingSound sound = new PendingSound();

    /**
     * Cria o NPC com a vida cheia.
     *
     * @param name nome do NPC
     * @param maxHealth vida máxima
     */
    protected Npc(String name, int maxHealth) {
        super(name, maxHealth);
    }

    @Override
    protected void onDeath() {
        isMovingWander = false;
        sound.clear();
    }

    /**
     * Atualiza a IA do NPC (chamado uma vez por frame).
     *
     * @param tpf tempo do frame, em segundos
     * @param player o jogador
     * @param world consulta da altura do terreno
     */
    public abstract void updateAI(float tpf, Character player, WorldQuery world);

    /**
     * Escolhe o alvo do NPC (chamado antes de updateAI). Por omissão não faz nada:
     * cada subclasse com alvos (cão, villager, zombie) faz @Override.
     *
     * @param npcs procura de outros NPCs
     * @param player o jogador
     */
    public void chooseTarget(NpcQuery npcs, Character player) {}

    /**
     * Caminho do modelo 3D do NPC (usado pelo RenderAppState).
     *
     * @return caminho do modelo nos assets
     */
    public abstract String getModelPath();

    /**
     * Tipo deste NPC, guardado no save e usado para o recriar com {@link NpcKind#create()}.
     * É abstrato para que cada NPC novo seja obrigado a indicar o seu tipo.
     *
     * @return o tipo deste NPC
     */
    public abstract NpcKind getKind();

    /**
     * Caminho do som a tocar neste frame (usado pelo RenderAppState); limpa-o.
     *
     * @return caminho do som, ou null se não houver (ou se o NPC estiver morto)
     */
    public String consumeSoundPath() {
        return isDead() ? null : sound.consume();
    }

    /**
     * Marca um som para tocar no próximo frame (substitui o que estiver pendente).
     *
     * @param path caminho do som nos assets
     */
    protected void playSound(String path) { sound.set(path); }

    /**
     * Marca um som só se não houver outro pendente.
     *
     * @param path caminho do som nos assets
     */
    protected void playSoundIfQuiet(String path) { sound.setIfEmpty(path); }

    /**
     * Distância horizontal (no plano XZ) até outra personagem.
     *
     * @param other a outra personagem
     * @return distância em metros, ignorando a altura
     */
    protected float distanceXZ(Character other) {
        Vec3 tp = other.getPosition();
        float dx = tp.x - position.x;
        float dz = tp.z - position.z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Diz se consegue atacar corpo a corpo outra personagem: está ao alcance na horizontal,
     * a uma altura parecida e sem blocos sólidos pelo meio.
     *
     * @param other    a vítima
     * @param distance distância horizontal até ela (de {@link #distanceXZ})
     * @param range    alcance do ataque
     * @param world    mundo, para saber onde há blocos sólidos
     * @return {@code true} se o ataque pode acertar
     */
    protected boolean canReach(Character other, float distance, float range, WorldQuery world) {
        if (distance > range) return false;
        if (Math.abs(other.getPosition().y - position.y) > ATTACK_MAX_HEIGHT_DIFF) return false;
        return hasLineOfSight(other, world);
    }

    /**
     * Diz se não há blocos sólidos entre os olhos deste NPC e os da outra personagem.
     *
     * @param other a outra personagem
     * @param world mundo, para saber onde há blocos sólidos
     * @return {@code true} se a linha entre os dois estiver livre
     */
    protected boolean hasLineOfSight(Character other, WorldQuery world) {
        Vec3 to = other.getPosition();
        float x0 = position.x, y0 = position.y + NPC_EYE_HEIGHT, z0 = position.z;
        float dx = to.x - x0, dy = (to.y + NPC_EYE_HEIGHT) - y0, dz = to.z - z0;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        int steps = Math.max(1, (int) Math.ceil(length / LINE_OF_SIGHT_STEP));
        for (int i = 1; i < steps; i++) {
            float t = (float) i / steps;
            int bx = (int) Math.floor(x0 + dx * t);
            int by = (int) Math.floor(y0 + dy * t);
            int bz = (int) Math.floor(z0 + dz * t);
            if (world.isSolid(bx, by, bz)) return false;
        }
        return true;
    }

    /**
     * Dá um passo em linha reta na direção do alvo, sem o ultrapassar.
     *
     * @param target personagem a perseguir
     * @param distance distância atual ao alvo no plano XZ (tem de ser maior que 0)
     * @param speed velocidade (m/s)
     * @param tpf tempo do frame, em segundos
     * @param world consulta da altura do terreno
     */
    protected void chase(Character target, float distance, float speed, float tpf, WorldQuery world) {
        Vec3 tp = target.getPosition();
        float step = Math.min(speed * tpf, distance);
        moveTowards((tp.x - position.x) / distance, (tp.z - position.z) / distance, step, DEFAULT_MAX_JUMP, world);
    }

    /**
     * Obtém a direção para a qual o NPC está virado.
     *
     * @return ângulo em radianos (0 = +z)
     */
    public float getHeading() { return heading; }

    /**
     * Define a direção para a qual o NPC está virado.
     *
     * @param heading ângulo em radianos (0 = +z)
     */
    protected void setHeading(float heading) { this.heading = heading; }

    /**
     * Define o centro do wandering.
     *
     * @param x centro x
     * @param z centro z
     */
    protected void setWanderCenter(float x, float z) {
        this.wanderCenterX = x;
        this.wanderCenterZ = z;
    }

    /** Reinicia o ciclo de vaguear na posição atual do NPC. */
    protected void resetWanderingHere() {
        setWanderCenter(position.x, position.z);
        isMovingWander = false;
        resetWanderTimer();
    }

    /**
     * Atualiza o comportamento de wandering do NPC: espera, escolhe um destino e anda até lá.
     *
     * @param tpf tempo do frame, em segundos
     * @param wanderSpeed velocidade a passear (m/s)
     * @param wanderRadius raio à volta do centro onde escolhe destinos
     * @param world consulta da altura do terreno
     * @return true se está a andar neste frame
     */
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

    /**
     * Move o NPC numa direção respeitando a altura do terreno e o limite de salto.
     *
     * @param dirX componente x da direção (normalizada)
     * @param dirZ componente z da direção (normalizada)
     * @param step distância a andar (m)
     * @param maxJump desnível máximo que consegue subir
     * @param world consulta da altura do terreno
     * @return true se se moveu; false se o passo daria para uma parede ou terreno não carregado
     */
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

    /**
     * Raio (no plano XZ) usado nas colisões entre NPCs.
     *
     * @return raio em metros
     */
    public float getCollisionRadius() {
        return 0.4f;
    }

    /**
     * Empurra o NPC (colisões entre NPCs) sem mudar a direção para onde está virado.
     * Não empurra para dentro de paredes nem para terreno não carregado.
     *
     * @param dx deslocamento em x
     * @param dz deslocamento em z
     * @param world consulta da altura do terreno
     * @return true se foi empurrado
     */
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

    /**
     * Dano com o knockback padrão dos NPCs (ex.: quando o jogador ataca).
     *
     * @param damage dano a sofrer
     * @param dirX componente x da direção do empurrão
     * @param dirZ componente z da direção do empurrão
     */
    public void hit(int damage, float dirX, float dirZ) {
        hit(damage, dirX, dirZ, 8f, 4.5f);
    }

    /**
     * Aplica o knockback pendente: move o NPC com gravidade e atrito até parar.
     *
     * @param tpf tempo do frame, em segundos
     * @param world consulta da altura do terreno
     * @return true enquanto ainda está a ser empurrado (a IA normal fica em pausa)
     */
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