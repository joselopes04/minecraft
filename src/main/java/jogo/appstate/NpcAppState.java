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
import jogo.gameobject.character.Villager;
import jogo.gameobject.character.Zombie;
import jogo.gameobject.character.ZombieVillager;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// Classe que faz a gestão dos NPCs no jogo
public class NpcAppState extends BaseAppState {

    private final GameRegistry registry;
    private final PlayerAppState playerState;
    private final WorldAppState worldState;
    private final List<Npc> npcs = new ArrayList<>(); // Lista de NPCs ativos no jogo
    private WorldQuery groundHeightProvider; // Interface para consulta de informações do mundo
    private float spawnTimer = WorldConfig.Spawning.INTERVAL; // tempo até ao próximo spawn de zombie
    private float villagerSpawnTimer = WorldConfig.Spawning.ALLY_INTERVAL; // tempo até ao próximo villager
    private float dogSpawnTimer = WorldConfig.Spawning.ALLY_INTERVAL; // tempo até ao próximo cão
    private int zombieKills = 0; // zombies mortos desde a última morte do jogador
    private int bestZombieKills = 0; // recorde de zombies mortos (guardado no save do mundo)

    // Construtor
    public NpcAppState(GameRegistry registry, PlayerAppState playerState, WorldAppState worldState) {
        this.registry = registry;
        this.playerState = playerState;
        this.worldState = worldState;
    }

    // Prepara o estado inicial do aplicativo
    @Override
    protected void initialize(Application app) {
        VoxelWorld voxelWorld = worldState.getVoxelWorld();

        // Implementação da interface WorldQuery para obter a altura do terreno
        groundHeightProvider = new WorldQuery() {
            @Override
            public int getGroundHeight(int x, int z) {
                return voxelWorld.getTopSolidY(x, z);
            }
        };
    }

    // Adiciona um NPC à lista de NPCs ativos e registra no GameRegistry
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
                toSpawn.add(placedAt(new Villager(), zv.getPosition()));
                registry.remove(npc);
                it.remove();
                continue;
            }
            if (npc.isDead()) {
                if (npc instanceof Zombie) { // inclui BabyZombie e ZombieVillager
                    zombieKills++;
                    bestZombieKills = Math.max(bestZombieKills, zombieKills);
                } else if (npc instanceof Villager v && v.wasKilledByZombie()) { // morto por zombie: vira zombie villager
                    toSpawn.add(placedAt(new ZombieVillager(), v.getPosition()));
                }
                registry.remove(npc);
                it.remove();
                continue;
            }
            if (npc instanceof Dog dog && dog.isTamed()) {
                dog.setTarget(findZombieTarget(dog));
            } else if (npc instanceof Villager villager) {
                villager.setThreat(findThreat(villager));
            } else if (npc instanceof Zombie zombie) {
                zombie.setTarget(findAllyTarget(zombie));
            }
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

    // Zombie vivo mais próximo do cão, entre os que estão perto do jogador (null se nenhum)
    private Zombie findZombieTarget(Dog dog) {
        Vec3 p = playerState.getPlayer().getPosition();
        float maxDistSq = Dog.getDetectDist() * Dog.getDetectDist();
        Zombie best = null;
        float bestDistSq = Float.MAX_VALUE;
        for (Npc npc : npcs) {
            if (!(npc instanceof Zombie zombie) || zombie.isDead()) continue;
            float pdx = zombie.getPosition().x - p.x;
            float pdz = zombie.getPosition().z - p.z;
            if (pdx * pdx + pdz * pdz > maxDistSq) continue;
            float ddx = zombie.getPosition().x - dog.getPosition().x;
            float ddz = zombie.getPosition().z - dog.getPosition().z;
            float d = ddx * ddx + ddz * ddz;
            if (d < bestDistSq) {
                bestDistSq = d;
                best = zombie;
            }
        }
        return best;
    }

    // Zombie vivo mais próximo do villager, dentro da distância de fuga (null se nenhum)
    private Zombie findThreat(Villager villager) {
        Vec3 v = villager.getPosition();
        float maxDist = Villager.getFleeDist();
        float bestDistSq = maxDist * maxDist;
        Zombie best = null;
        for (Npc npc : npcs) {
            if (!(npc instanceof Zombie zombie) || zombie.isDead()) continue;
            float dx = zombie.getPosition().x - v.x;
            float dz = zombie.getPosition().z - v.z;
            float d = dx * dx + dz * dz;
            if (d < bestDistSq) {
                bestDistSq = d;
                best = zombie;
            }
        }
        return best;
    }

    // Aliado vivo mais próximo do zombie (cão domado ou qualquer villager), se estiver
    // mais perto do que o jogador (null = atacar o jogador)
    private Ally findAllyTarget(Zombie zombie) {
        Vec3 z = zombie.getPosition();
        Vec3 p = playerState.getPlayer().getPosition();
        float pdx = p.x - z.x;
        float pdz = p.z - z.z;
        float maxDist = Zombie.getAllyDetectDist();
        float bestDistSq = Math.min(maxDist * maxDist, pdx * pdx + pdz * pdz);
        Ally best = null;
        for (Npc npc : npcs) {
            if (!(npc instanceof Ally ally) || ally.isDead()) continue;
            boolean isTarget = ally instanceof Villager || (ally instanceof Dog && ally.isTamed());
            if (!isTarget) continue;
            float dx = ally.getPosition().x - z.x;
            float dz = ally.getPosition().z - z.z;
            float d = dx * dx + dz * dz;
            if (d < bestDistSq) {
                bestDistSq = d;
                best = ally;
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
            for (int j = i + 1; j < npcs.size(); j++) {
                Npc b = npcs.get(j);
                if (b.isDead()) continue;

                float dy = Math.abs(b.getPosition().y - a.getPosition().y);
                if (dy > 1.5f) continue; // alturas diferentes: não colidem

                float dx = b.getPosition().x - a.getPosition().x;
                float dz = b.getPosition().z - a.getPosition().z;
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
    private static Npc placedAt(Npc npc, Vec3 pos) {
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

    // Remove todos os zombies (usado quando o jogador morre)
    public void resetEnemies() {
        Iterator<Npc> it = npcs.iterator();
        while (it.hasNext()) {
            Npc npc = it.next();
            if (npc instanceof Zombie) { // inclui BabyZombie
                registry.remove(npc);
                it.remove();
            }
        }
        spawnTimer = WorldConfig.Spawning.INTERVAL;
        zombieKills = 0; // a morte reinicia o contador (o recorde mantém-se)
    }

    public int getZombieKills() {
        return zombieKills;
    }

    public int getBestZombieKills() {
        return bestZombieKills;
    }

    // Repõe o recorde vindo do save do mundo
    public void setBestZombieKills(int best) {
        this.bestZombieKills = Math.max(0, best);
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