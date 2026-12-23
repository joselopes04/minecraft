package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import jogo.config.WorldConfig;
import jogo.engine.GameRegistry;
import jogo.framework.math.Vec3;
import jogo.framework.world.WorldQuery;
import jogo.gameobject.character.Ally;
import jogo.gameobject.character.BabyZombie;
import jogo.gameobject.character.Dog;
import jogo.gameobject.character.Npc;
import jogo.gameobject.character.NpcKind;
import jogo.gameobject.character.NpcQuery;
import jogo.gameobject.character.Villager;
import jogo.gameobject.character.Zombie;
import jogo.gameobject.character.ZombieVillager;
import jogo.save.SaveGame;
import jogo.save.ScoreTracker;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Faz a gestão dos NPCs no jogo: spawns (zombies à noite, aliados de dia), IA, colisões entre NPCs,
 * mortes e pontuações. Também implementa {@link NpcQuery}, para os NPCs procurarem outros NPCs.
 */
public class NpcAppState extends BaseAppState implements NpcQuery {

    private final GameRegistry registry;
    private final PlayerAppState playerState;
    private final WorldAppState worldState;
    private final List<Npc> npcs = new ArrayList<>(); // Lista de NPCs ativos no jogo
    private WorldQuery groundHeightProvider; // Interface para consulta de informações do mundo
    private float spawnTimer = WorldConfig.Spawning.ZOMBIE_INTERVAL; // tempo até ao próximo spawn de zombie
    private float villagerSpawnTimer = WorldConfig.Spawning.ALLY_INTERVAL; // tempo até ao próximo villager
    private float dogSpawnTimer = WorldConfig.Spawning.ALLY_INTERVAL; // tempo até ao próximo cão
    private final ScoreTracker scores = new ScoreTracker(); // pontuações (ronda, mundo e leaderboard)

    /**
     * Cria o gestor de NPCs.
     *
     * @param registry registo onde os NPCs são adicionados e removidos
     * @param playerState estado do jogador (posição, dano)
     * @param worldState mundo voxel (altura do terreno, número do mundo)
     */
    public NpcAppState(GameRegistry registry, PlayerAppState playerState, WorldAppState worldState) {
        this.registry = registry;
        this.playerState = playerState;
        this.worldState = worldState;
    }

    // Prepara o estado inicial do aplicativo
    @Override
    protected void initialize(Application app) {
        VoxelWorld voxelWorld = worldState.getVoxelWorld();

        // Implementação da interface WorldQuery para obter a altura do terreno e saber onde há blocos sólidos
        groundHeightProvider = new WorldQuery() {
            @Override
            public int getGroundHeight(int x, int z) {
                return voxelWorld.getTopSolidY(x, z);
            }

            @Override
            public boolean isSolid(int x, int y, int z) {
                return voxelWorld.isSolid(x, y, z);
            }
        };
    }

    /**
     * Adiciona um NPC à lista de NPCs ativos e regista-o no GameRegistry.
     *
     * @param npc NPC a adicionar
     */
    public void addNpc(Npc npc) {
        npcs.add(npc);
        registry.add(npc);
    }

    // Atualiza o estado de cada NPC com base no tempo decorrido, na posição do
    // jogador e na altura do terreno
    @Override
    public void update(float tpf) {
        // Se o jogador não estiver presente, não atualiza os NPCs
        if (playerState.getPlayer() == null)
            return;
        // Remover NPCs mortos e atualizar os restantes
        List<Npc> toSpawn = new ArrayList<>(); // NPCs que nascem de transformações (adicionados depois do ciclo)
        Iterator<Npc> it = npcs.iterator();
        while (it.hasNext()) {
            Npc npc = it.next();
            if (npc instanceof ZombieVillager zv && zv.isCured()) { // curado com diamante: volta a villager
                toSpawn.add(positionedAt(new Villager(), zv.getPosition()));
                registry.remove(npc);
                it.remove();
                continue;
            }
            if (npc.isDead()) {
                if (npc instanceof Zombie) { // inclui BabyZombie e ZombieVillager
                    scores.addKill();
                } else if (npc instanceof Villager v && v.wasKilledByZombie()) { // morto por zombie: vira zombie villager
                    toSpawn.add(positionedAt(new ZombieVillager(), v.getPosition()));
                }
                registry.remove(npc);
                it.remove();
                continue;
            }
            // Longe demais: desaparece (não conta como kill); os aliados domesticados nunca desaparecem
            if (!(npc instanceof Ally a && a.isTamed()) && npc.getPosition().distSqXZ(playerState.getPlayer().getPosition())
                    >= WorldConfig.Spawning.DESPAWN_DIST * WorldConfig.Spawning.DESPAWN_DIST) {
                registry.remove(npc);
                it.remove();
                continue;
            }
            npc.chooseTarget(this, playerState.getPlayer()); // polimorfismo: cada NPC escolhe o seu alvo
            npc.updateAI(tpf, playerState.getPlayer(), groundHeightProvider);
            Vec3 feet = npc.getPosition();
            npc.updateLavaDamage(worldState.isInLava(feet.x, feet.y, feet.z), tpf);
        }
        for (Npc npc : toSpawn) {
            spawnAt(npc, npc.getPosition());
        }

        // Impede que os NPCs se sobreponham
        resolveNpcCollisions();

        // Spawn de zombies: o intervalo depende do dia/noite e do número do dia
        DayNightAppState dayNight = getState(DayNightAppState.class);
        if (dayNight != null && dayNight.isNight()) {
            spawnTimer -= tpf;
            if (spawnTimer <= 0f) {
                trySpawnZombie();
                spawnTimer = dayNight.getSpawnInterval();
            }
        } else if (dayNight != null) {
            // Spawn de villagers e cães: só de dia, com a mesma taxa (timers independentes)
            villagerSpawnTimer -= tpf;
            if (villagerSpawnTimer <= 0f) {
                trySpawnAlly(new Villager());
                villagerSpawnTimer = WorldConfig.Spawning.ALLY_INTERVAL;
            }
            dogSpawnTimer -= tpf;
            if (dogSpawnTimer <= 0f) {
                trySpawnAlly(new Dog());
                dogSpawnTimer = WorldConfig.Spawning.ALLY_INTERVAL;
            }
        }
    }

    // Procura genérica usada por todos os NPCs (ver NpcQuery): o NPC vivo mais próximo
    // de 'from', do tipo pedido, que passe no filtro e esteja abaixo do limite
    @Override
    public <T extends Npc> T nearest(Class<T> type, Vec3 from, float maxDistSq, Predicate<T> filter) {
        T best = null;
        float bestDistSq = maxDistSq;
        for (Npc npc : npcs) {
            if (!type.isInstance(npc) || npc.isDead()) continue;
            T candidate = type.cast(npc);
            if (!filter.test(candidate)) continue;
            float d = candidate.getPosition().distSqXZ(from);
            if (d < bestDistSq) {
                bestDistSq = d;
                best = candidate;
            }
        }
        return best;
    }

    // Colisões entre NPCs: se dois estiverem mais próximos (no plano XZ) do que a
    // soma dos raios, cada um é afastado metade da sobreposição.
    private void resolveNpcCollisions() {
        for (int i = 0; i < npcs.size(); i++) {
            Npc a = npcs.get(i);
            if (a.isDead()) continue;
            Vec3 pa = a.getPosition(); // getPosition() copia: lê-se uma vez, não em cada par
            for (int j = i + 1; j < npcs.size(); j++) {
                Npc b = npcs.get(j);
                if (b.isDead()) continue;
                Vec3 pb = b.getPosition();

                float dy = Math.abs(pb.y - pa.y);
                if (dy > 1.5f) continue; // alturas diferentes: não colidem

                float dx = pb.x - pa.x;
                float dz = pb.z - pa.z;
                float minDist = a.getCollisionRadius() + b.getCollisionRadius();
                float distSq = dx * dx + dz * dz;
                if (distSq >= minDist * minDist) continue;

                float dist = (float) Math.sqrt(distSq);
                float nx, nz;
                if (dist < 1e-4f) {
                    // Exatamente no mesmo sítio: escolhe uma direção aleatória
                    double ang = Math.random() * Math.PI * 2;
                    nx = (float) Math.cos(ang);
                    nz = (float) Math.sin(ang);
                } else {
                    nx = dx / dist;
                    nz = dz / dist;
                }
                float push = (minDist - dist) * 0.5f;
                a.pushBy(-nx * push, -nz * push, groundHeightProvider);
                b.pushBy(nx * push, nz * push, groundHeightProvider);
                pa = a.getPosition(); // o a foi empurrado: os pares seguintes usam a posição nova
            }
        }
    }

    // Procura uma posição à volta do jogador, em chão firme e fora de água e lava (null se falhar)
    private Vec3 findSpawnPosition() {
        Vec3 p = playerState.getPlayer().getPosition();
        for (int i = 0; i < WorldConfig.Spawning.ATTEMPTS; i++) {
            double ang = Math.random() * Math.PI * 2;
            double dist = WorldConfig.Spawning.MIN_DIST
                    + Math.random() * (WorldConfig.Spawning.MAX_DIST - WorldConfig.Spawning.MIN_DIST);
            int x = (int) Math.floor(p.x + Math.cos(ang) * dist);
            int z = (int) Math.floor(p.z + Math.sin(ang) * dist);

            int y = groundHeightProvider.getGroundHeight(x, z);
            if (y < 0) continue; // coluna ainda não carregada
            byte spawnBlock = worldState.getBlockAt(x, y + 1, z);
            if (spawnBlock == VoxelPalette.WATER_ID || spawnBlock == VoxelPalette.LAVA_ID) continue; // não nasce na água nem na lava

            return new Vec3(x + 0.5f, y + 1f, z + 0.5f);
        }
        return null;
    }

    // Coloca o NPC numa posição de spawn válida e adiciona-o ao jogo
    private void spawnAt(Npc npc, Vec3 pos) {
        npc.setPosition(pos.x, pos.y, pos.z);
        addNpc(npc);
        System.out.println("[Spawn] " + npc.getName() + " em (" + (int) Math.floor(pos.x) + ", " + (int) pos.y
                + ", " + (int) Math.floor(pos.z) + ")");
    }

    // Coloca o NPC na mesma posição de outro (usado nas transformações villager <-> zombie villager)
    private static Npc positionedAt(Npc npc, Vec3 pos) {
        npc.setPosition(pos.x, pos.y, pos.z);
        return npc;
    }

    // Tenta criar um zombie à volta do jogador
    private void trySpawnZombie() {
        Vec3 pos = findSpawnPosition();
        if (pos == null) return;
        boolean baby = Math.random() < WorldConfig.Spawning.BABY_CHANCE;
        spawnAt(baby ? new BabyZombie() : new Zombie(), pos);
    }

    // Tenta criar um aliado (villager ou cão) à volta do jogador
    private void trySpawnAlly(Npc ally) {
        Vec3 pos = findSpawnPosition();
        if (pos == null) return;
        spawnAt(ally, pos);
    }

    /**
     * Remove todos os zombies e fecha a ronda (usado quando o jogador morre).
     *
     * @param dayReached o dia em que o jogador morreu, lido antes de o ciclo voltar ao Dia 1
     */
    public void resetEnemies(int dayReached) {
        Iterator<Npc> it = npcs.iterator();
        while (it.hasNext()) {
            Npc npc = it.next();
            if (npc instanceof Zombie) { // inclui BabyZombie
                registry.remove(npc);
                it.remove();
            }
        }
        spawnTimer = WorldConfig.Spawning.ZOMBIE_INTERVAL;
        scores.endRound(dayReached, worldState.getSaveSlot()); // a ronda acabou: fila do mundo e leaderboard
    }

    /**
     * Devolve o contador de pontuações.
     *
     * @return as pontuações (ronda atual, melhores do mundo e leaderboard comum)
     */
    public ScoreTracker getScores() {
        return scores;
    }

    /**
     * O essencial de cada NPC vivo, para o save.
     *
     * @return um registo por NPC vivo
     */
    public List<SaveGame.NpcSave> exportNpcs() {
        List<SaveGame.NpcSave> list = new ArrayList<>();
        for (Npc npc : npcs) {
            if (npc.isDead()) continue;
            Vec3 p = npc.getPosition();
            list.add(new SaveGame.NpcSave(npc.getKind().name(), p.x, p.y, p.z, npc.getHealth(),
                    npc instanceof Ally a && a.isTamed()));
        }
        return list;
    }

    /**
     * Recria os NPCs vindos do save pela factory NpcKind, sem reflexão. Tipos desconhecidos são ignorados.
     *
     * @param saved NPCs guardados (null → nenhum)
     */
    public void restoreNpcs(List<SaveGame.NpcSave> saved) {
        if (saved == null) return;
        for (SaveGame.NpcSave s : saved) {
            NpcKind kind = NpcKind.fromSaved(s.type());
            if (kind == null) {
                System.err.println("NPC do save ignorado: " + s.type());
                continue;
            }
            Npc npc = kind.create();
            npc.setPosition(s.x(), s.y(), s.z());
            npc.setHealth(s.health());
            if (npc instanceof Ally a) a.setTamed(s.tamed());
            addNpc(npc);
        }
    }

    // Remove todos os NPCs da lista de NPCs ativos e do GameRegistry
    @Override
    protected void cleanup(Application app) {
        npcs.forEach(registry::remove);
        npcs.clear();
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }
}