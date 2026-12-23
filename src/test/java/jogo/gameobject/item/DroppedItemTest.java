package jogo.gameobject.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jogo.config.WorldConfig;
import jogo.framework.math.Vec3;
import jogo.voxel.StonePart;
import jogo.voxel.StoneType;

/** Física do item largado no chão (classe pura, testável sem jME). */
class DroppedItemTest {

    private static DroppedItem drop(Vec3 pos, Vec3 vel) {
        return new DroppedItem(new FamilyItem<>(StoneType.STONE, StonePart.RAW), pos, vel);
    }

    private static void simulate(DroppedItem d, float seconds, float groundY) {
        for (float t = 0; t < seconds; t += 0.05f) d.update(0.05f, groundY);
    }

    @Test
    void caiEParaNoChao() {
        DroppedItem d = drop(new Vec3(0, 5, 0), new Vec3(0, 0, 0));
        simulate(d, 3f, 0f);
        assertEquals(0.25f, d.getPosition().y, 0.051f); // 0.25 ± efeito de flutuar
        d.update(0.05f, 0f);
        float y = d.getPosition().y;
        d.update(0.05f, 0f);
        assertEquals(y, d.getPosition().y, 0.02f); // parado no chão, só flutua
    }

    @Test
    void andaComAVelocidadeInicial() {
        DroppedItem d = drop(new Vec3(0, 50, 0), new Vec3(5, 0, 0));
        d.update(0.1f, -100f);
        assertEquals(0.5f, d.getPosition().x, 1e-4f);
    }

    @Test
    void soSeApanhaAoFimDeMeioSegundo() {
        DroppedItem d = drop(new Vec3(0, 1, 0), new Vec3(0, 0, 0));
        d.update(0.4f, 0f);
        assertFalse(d.canPickup());
        d.update(0.2f, 0f);
        assertTrue(d.canPickup());
    }

    @Test
    void naoExpiraAntesDoTempo() {
        DroppedItem d = drop(new Vec3(0, 1, 0), new Vec3(0, 0, 0));
        d.update(WorldConfig.Items.DESPAWN_SECONDS - 0.1f, 0f);
        assertFalse(d.isExpired());
    }

    @Test
    void expiraAoFimDoTempo() {
        DroppedItem d = drop(new Vec3(0, 1, 0), new Vec3(0, 0, 0));
        d.update(WorldConfig.Items.DESPAWN_SECONDS, 0f);
        assertTrue(d.isExpired());
    }

    @Test
    void idadeRestauradaDoSave() {
        DroppedItem d = new DroppedItem(new FamilyItem<>(StoneType.STONE, StonePart.RAW),
                new Vec3(0, 1, 0), new Vec3(0, 0, 0), WorldConfig.Items.DESPAWN_SECONDS - 0.1f);
        assertEquals(WorldConfig.Items.DESPAWN_SECONDS - 0.1f, d.getAge(), 1e-4f);
        assertFalse(d.isExpired());
        d.update(0.2f, 0f);
        assertTrue(d.isExpired());
    }

    private static DroppedItem stack(int qty, float x, float age) {
        return new DroppedItem(new FamilyItem<>(StoneType.STONE, StonePart.RAW).copyWithQuantity(qty),
                new Vec3(x, 1, 0), new Vec3(0, 0, 0), age);
    }

    @Test
    void juntaPilhasIguaisProximas() {
        DroppedItem a = stack(3, 0f, 100f);
        DroppedItem b = stack(5, 0.5f, 20f);
        assertTrue(a.mergeFrom(b));
        assertEquals(8, a.getItem().getQuantity());
        assertEquals(0, b.getItem().getQuantity());
        assertEquals(20f, a.getAge(), 1e-4f); // fica com a idade mais nova
    }

    @Test
    void naoJuntaPilhasLonge() {
        DroppedItem a = stack(3, 0f, 0f);
        DroppedItem b = stack(5, WorldConfig.Items.MERGE_DIST + 0.5f, 0f);
        assertFalse(a.mergeFrom(b));
        assertEquals(3, a.getItem().getQuantity());
    }

    @Test
    void naoJuntaItensDiferentes() {
        DroppedItem a = stack(3, 0f, 0f);
        DroppedItem b = new DroppedItem(new FamilyItem<>(StoneType.STONE, StonePart.POLISHED),
                new Vec3(0, 1, 0), new Vec3(0, 0, 0));
        assertFalse(a.mergeFrom(b));
    }

    @Test
    void naoPassaDoMaximoDaPilha() {
        DroppedItem a = stack(60, 0f, 0f);
        DroppedItem b = stack(10, 0f, 0f);
        assertFalse(a.mergeFrom(b)); // b não fica vazio
        assertEquals(a.getItem().getMaxStackSize(), a.getItem().getQuantity());
        assertEquals(70 - a.getItem().getMaxStackSize(), b.getItem().getQuantity());
    }

    @Test
    void rodaEFicaEntreZeroEDoisPi() {
        DroppedItem d = drop(new Vec3(0, 1, 0), new Vec3(0, 0, 0));
        float before = d.getYaw();
        d.update(0.1f, 0f);
        assertTrue(d.getYaw() > before);
        for (int i = 0; i < 1000; i++) {
            d.update(0.1f, 0f);
            assertTrue(d.getYaw() >= 0f && d.getYaw() < 2 * Math.PI);
        }
    }
}
