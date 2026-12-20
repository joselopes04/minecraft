package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import jogo.engine.GameRegistry;
import jogo.framework.world.WorldQuery;
import jogo.gameobject.character.BabyZombie;
import jogo.gameobject.character.Dog;
import jogo.gameobject.character.Npc;
import jogo.gameobject.character.Zombie;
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

        var spawn = worldState.getRecommendedSpawnPosition();
        Dog dog = new Dog();
        Zombie zombie = new Zombie();
        BabyZombie babyZombie = new BabyZombie();
        babyZombie.setPosition((float) (spawn.x + Math.random() * 4f - 2f), spawn.y, (float) spawn.z);
        dog.setPosition((float) (spawn.x + Math.random() * 4f - 2f), spawn.y, (float) spawn.z);
        zombie.setPosition((float) (spawn.x + Math.random() * 4f - 2f), spawn.y, (float) spawn.z);
        addNpc(dog);
        addNpc(zombie);
        addNpc(babyZombie);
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
        // Atualiza os npcs
        Iterator<Npc> it = npcs.iterator();
        while (it.hasNext()) {
            Npc npc = it.next();
            if (npc.isDead()) {
                registry.remove(npc);
                it.remove();
                continue;
            }
            npc.updateAI(tpf, playerState.getPlayer(), groundHeightProvider);
        }
    }

    // Remove um NPC da lista de NPCs ativos e do GameRegistry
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