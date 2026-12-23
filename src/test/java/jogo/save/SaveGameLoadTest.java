package jogo.save;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import jogo.gameobject.item.FamilyItem;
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

    @Test
    void carregaUmSaveValido() throws IOException {
        Map<ChunkPos, byte[]> columns = new HashMap<>();
        columns.put(new ChunkPos(1, 2), new byte[] {1, 2, 3});
        Container chest = new Container(ContainerKind.CHEST, "Baú", 27);
        chest.setItem(0, new FamilyItem<>(StoneType.STONE, StonePart.RAW));
        Map<BlockPos, Container> containers = new HashMap<>();
        containers.put(new BlockPos(0, 64, 0), chest);
        List<SaveGame.NpcSave> npcs = new ArrayList<>(List.of(new SaveGame.NpcSave("ZOMBIE", 1, 2, 3, 20, false)));
        List<SaveGame.DropSave> drops = List.of(
                new SaveGame.DropSave(new FamilyItem<>(StoneType.STONE, StonePart.RAW), 0, 0, 0));

        SaveGame save = new SaveGame(42L, columns, containers,
                new Container(ContainerKind.GENERIC, "Hotbar", 9),
                new Container(ContainerKind.INVENTORY, "Inventário", 27),
                0, 1, 2, 3, 0, 0, 5, List.of(5, 3), 20, 2, 0.5f, 1, npcs, drops);

        SaveGame loaded = SaveGame.load(write(save));

        assertEquals(42L, loaded.seed());
        assertArrayEquals(new byte[] {1, 2, 3}, loaded.columns().get(new ChunkPos(1, 2)));
        assertInstanceOf(FamilyItem.class, loaded.containers().get(new BlockPos(0, 64, 0)).getItem(0));
        assertEquals("ZOMBIE", loaded.npcs().get(0).type());
        assertEquals(1, loaded.drops().size());
    }

    // InetSocketAddress é serializável mas está fora do jogo: o filtro tem de a recusar
    @Test
    void recusaClassesForaDoJogo() throws IOException {
        Path file = write(new java.net.InetSocketAddress(80));
        IOException e = assertThrows(IOException.class, () -> SaveGame.load(file));
        assertInstanceOf(InvalidClassException.class, e.getCause());
    }
}
