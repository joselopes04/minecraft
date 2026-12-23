package jogo.gameobject.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jogo.config.WorldConfig;
import jogo.framework.math.Vec3;
import jogo.voxel.StonePart;
import jogo.voxel.StoneType;

/** Itens no chão fora do WorldAppState (issue #116). */
class DroppedItemManagerTest {

    /** Chão plano: blocos até y = -1, por isso os itens pousam em y = 0. */
    private static final DroppedItemManager.Terrain FLAT = new DroppedItemManager.Terrain() {
        @Override public boolean isColumnLoaded(int x, int z) { return true; }
        @Override public boolean hasBlock(int x, int y, int z) { return y < 0; }
    };
    private static final DroppedItemManager.Terrain NOT_LOADED = new DroppedItemManager.Terrain() {
        @Override public boolean isColumnLoaded(int x, int z) { return false; }
        @Override public boolean hasBlock(int x, int y, int z) { return false; }
    };
    private static final Vec3 FAR = new Vec3(1000, 0, 1000); // jogador longe: não apanha nada

    private final List<DroppedItem> removed = new ArrayList<>();
    private DroppedItemManager manager;

    @BeforeEach
    void setUp() {
        manager = new DroppedItemManager(removed::add);
    }

    private static Item stone(int qty) {
        return new FamilyItem<>(StoneType.STONE, StonePart.RAW, qty);
    }

    private DroppedItem spawnAt(float x, float y, float z, int qty) {
        return manager.spawn(stone(qty), new Vec3(x, y, z), new Vec3(0, 0, 0), 0f);
    }

    private void simulate(float seconds, DroppedItemManager.Terrain terrain, Vec3 player, boolean accept) {
        for (float t = 0; t < seconds; t += 0.05f) manager.update(0.05f, terrain, player, item -> accept);
    }

    @Test
    void noLimiteSaiOMaisAntigo() {
        DroppedItem first = spawnAt(0, 0, 0, 1);
        for (int i = 1; i < WorldConfig.Items.MAX_DROPPED; i++) spawnAt(i * 5f, 0, 0, 1);
        assertTrue(removed.isEmpty());

        spawnAt(-5, 0, 0, 1);
        assertEquals(List.of(first), removed);
        assertEquals(WorldConfig.Items.MAX_DROPPED, manager.getDrops().size());
        assertFalse(manager.getDrops().contains(first));
    }

    @Test
    void comAColunaPorCarregarNaoSeMexeNemEnvelhece() {
        DroppedItem d = spawnAt(0, 5, 0, 1);
        simulate(1f, NOT_LOADED, FAR, true);
        assertEquals(5f, d.getPosition().y, 1e-6);
        assertEquals(0f, d.getAge(), 1e-6);
    }

    @Test
    void caiEPousaNoChao() {
        DroppedItem d = spawnAt(0.5f, 3, 0.5f, 1);
        simulate(3f, FLAT, FAR, true);
        assertEquals(0.25f, d.getPosition().y, 0.051f); // 0.25 ± efeito de flutuar
    }

    @Test
    void expiraDepoisDoTempoDeVida() {
        DroppedItem d = manager.spawn(stone(1), new Vec3(0.5f, 0.25f, 0.5f), new Vec3(0, 0, 0),
                WorldConfig.Items.DESPAWN_SECONDS);
        manager.update(0.05f, FLAT, FAR, item -> true);
        assertEquals(List.of(d), removed);
        assertTrue(manager.getDrops().isEmpty());
    }

    @Test
    void eApanhadoSoDepoisDoAtrasoESeCouber() {
        Vec3 player = new Vec3(0.5f, 0.9f, 0.5f);
        DroppedItem d = spawnAt(0.5f, 0.25f, 0.5f, 1);
        manager.update(0.05f, FLAT, player, item -> true);
        assertTrue(manager.getDrops().contains(d)); // ainda não passou o atraso

        simulate(1f, FLAT, player, false); // inventário cheio
        assertTrue(manager.getDrops().contains(d));

        manager.update(0.05f, FLAT, player, item -> true);
        assertEquals(List.of(d), removed);
    }

    @Test
    void pilhasIguaisJuntasFundemSe() {
        DroppedItem a = spawnAt(0.5f, 0.25f, 0.5f, 3);
        DroppedItem b = spawnAt(0.8f, 0.25f, 0.5f, 4);
        simulate(WorldConfig.Items.MERGE_INTERVAL + 0.1f, FLAT, FAR, true);
        assertEquals(List.of(b), removed);
        assertEquals(1, manager.getDrops().size());
        assertSame(a, manager.getDrops().iterator().next());
        assertEquals(7, a.getItem().getQuantity());
    }
}
