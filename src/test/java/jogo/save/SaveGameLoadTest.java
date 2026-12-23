package jogo.save;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import jogo.gameobject.item.FamilyItem;
import jogo.gameobject.item.Item;
import jogo.interaction.BlockPos;
import jogo.inventory.Container;
import jogo.inventory.ContainerKind;
import jogo.voxel.ChunkPos;
import jogo.voxel.StonePart;
import jogo.voxel.StoneType;

/** O filtro do SaveGame.load aceita saves do jogo e recusa outras classes (issue #98). */
class SaveGameLoadTest {

    @TempDir
    Path dir;

    // Escreve um objeto qualquer no mesmo formato do save (GZIP + serialização)
    private Path write(Object obj) throws IOException {
        Path file = dir.resolve("mundo.dat");
        try (ObjectOutputStream out = new ObjectOutputStream(new GZIPOutputStream(Files.newOutputStream(file)))) {
            out.writeObject(obj);
        }
        return file;
    }

    // Escreve bytes já serializados no formato do save
    private Path writeRaw(byte[] serialized) throws IOException {
        Path file = dir.resolve("mundo.dat");
        try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(file))) {
            out.write(serialized);
        }
        return file;
    }

    private static byte[] serialize(Object obj) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(obj);
        }
        return bytes.toByteArray();
    }

    private static SaveGame sampleSave() {
        Map<ChunkPos, byte[]> columns = new HashMap<>();
        columns.put(new ChunkPos(1, 2), new byte[] {1, 2, 3});
        Container chest = new Container(ContainerKind.CHEST, "Baú", 27);
        chest.setItem(0, new FamilyItem<>(StoneType.STONE, StonePart.RAW));
        Map<BlockPos, Container> containers = new HashMap<>();
        containers.put(new BlockPos(0, 64, 0), chest);
        List<SaveGame.NpcSave> npcs = new ArrayList<>(List.of(new SaveGame.NpcSave("ZOMBIE", 1, 2, 3, 20, false)));
        List<SaveGame.DropSave> drops = List.of(
                new SaveGame.DropSave(new FamilyItem<>(StoneType.STONE, StonePart.RAW), 0, 0, 0, 12.5f));

        return new SaveGame(42L, columns, containers,
                new Container(ContainerKind.GENERIC, "Hotbar", 9),
                new Container(ContainerKind.INVENTORY, "Inventário", 27),
                0, 1, 2, 3, 0, 0, 5, List.of(5, 3), 20, 2, 0.5f, 1, npcs, drops);
    }

    // Ida e volta pelo código real de gravação (issue #83)
    @Test
    void guardarECarregarDevolveOsMesmosDados() throws IOException {
        SaveGame original = sampleSave();
        Path file = dir.resolve("mundo.dat");
        original.save(file);
        SaveGame loaded = SaveGame.load(file);

        assertFalse(Files.exists(dir.resolve("mundo.dat.tmp"))); // o temporário foi substituído
        assertEquals(original.seed(), loaded.seed());
        assertArrayEquals(new byte[] {1, 2, 3}, loaded.columns().get(new ChunkPos(1, 2)));
        Item stone = loaded.containers().get(new BlockPos(0, 64, 0)).getItem(0);
        assertTrue(stone.canStackWith(new FamilyItem<>(StoneType.STONE, StonePart.RAW)));
        assertEquals(9, loaded.hotbar().getSize());
        assertEquals(27, loaded.inventory().getSize());
        assertEquals(1f, loaded.x());
        assertEquals(2f, loaded.y());
        assertEquals(3f, loaded.z());
        assertEquals(List.of(5, 3), loaded.topKills());
        assertEquals(20, loaded.health());
        assertEquals(2, loaded.day());
        assertEquals(original.npcs(), loaded.npcs()); // records: comparam campo a campo
        assertEquals(12.5f, loaded.drops().get(0).age(), 1e-4f);
    }

    @Test
    void carregaUmSaveValido() throws IOException {
        SaveGame loaded = SaveGame.load(write(sampleSave()));

        assertEquals(42L, loaded.seed());
        assertArrayEquals(new byte[] {1, 2, 3}, loaded.columns().get(new ChunkPos(1, 2)));
        assertInstanceOf(FamilyItem.class, loaded.containers().get(new BlockPos(0, 64, 0)).getItem(0));
        assertEquals("ZOMBIE", loaded.npcs().get(0).type());
        assertEquals(1, loaded.drops().size());
        assertEquals(12.5f, loaded.drops().get(0).age(), 1e-4f); // o tempo de vida não recomeça ao carregar
    }

    // InetSocketAddress é serializável mas está fora do jogo: o filtro tem de a recusar
    @Test
    void recusaClassesForaDoJogo() throws IOException {
        Path file = write(new java.net.InetSocketAddress(80));
        SaveException e = assertThrows(SaveException.class, () -> SaveGame.load(file));
        assertInstanceOf(InvalidClassException.class, e.getCause());
        assertTrue(e.getMessage().contains("classe não permitida"), e.getMessage());
    }

    // serialVersionUID diferente (classe alterada de forma incompatível): também é InvalidClassException,
    // mas não foi o filtro que o recusou, por isso a mensagem tem de ser outra.
    // Usa-se o Container porque nos records (como o SaveGame) a Java não verifica o serialVersionUID.
    @Test
    void distingueVersaoIncompativel() throws IOException {
        byte[] bytes = serialize(sampleSave());
        byte[] name = Container.class.getName().getBytes(StandardCharsets.UTF_8);
        int uid = indexOf(bytes, name) + name.length; // o UID (8 bytes) vem logo a seguir ao nome da classe
        bytes[uid + 7] ^= 0x7F;

        SaveException e = assertThrows(SaveException.class, () -> SaveGame.load(writeRaw(bytes)));
        assertInstanceOf(InvalidClassException.class, e.getCause());
        assertTrue(e.getMessage().contains("versão incompatível"), e.getMessage());
    }

    // Save cortado a meio (o jogo fechou durante a escrita, disco cheio, ...): é um save corrompido, não um erro de disco
    @Test
    void saveTruncadoLancaSaveException() throws IOException {
        byte[] bytes = serialize(sampleSave());
        Path file = writeRaw(java.util.Arrays.copyOf(bytes, bytes.length / 2));
        SaveException e = assertThrows(SaveException.class, () -> SaveGame.load(file));
        assertTrue(e.getCause() != null);
    }

    // Bytes soltos, sem GZIP: falha logo no GZIPInputStream (escreve-se sem writeRaw, que comprimiria os bytes)
    @Test
    void ficheiroQueNaoEGzipLancaSaveException() throws IOException {
        Path file = Files.write(dir.resolve("mundo.dat"), new byte[] {1, 2, 3, 4, 5});
        assertInstanceOf(ZipException.class, assertThrows(SaveException.class, () -> SaveGame.load(file)).getCause());
    }

    private static int indexOf(byte[] data, byte[] pattern) {
        outer:
        for (int i = 0; i <= data.length - pattern.length; i++) {
            for (int j = 0; j < pattern.length; j++) if (data[i + j] != pattern[j]) continue outer;
            return i;
        }
        throw new AssertionError("padrão não encontrado");
    }
}
