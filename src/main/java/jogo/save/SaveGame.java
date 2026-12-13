package jogo.save;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import jogo.interaction.BlockPos;
import jogo.inventory.Container;

/**
 * Tudo o que é guardado de um mundo. A Java escreve/lê o objeto inteiro de uma vez
 * (serialização), comprimido com GZIP, em saves/mundoN.dat.
 */
public record SaveGame(
        byte[] blocks,                              // todos os blocos do mundo
        HashMap<BlockPos, Container> containers,    // conteúdo dos baús
        Container hotbar,
        Container inventory,
        int selectedSlot,
        float x, float y, float z, float yaw, float pitch // posição e direção do jogador
) implements Serializable {

    private static final long serialVersionUID = 1L;

    public static Path pathFor(int slot) {
        return Paths.get("saves", "mundo" + slot + ".dat");
    }

    public static boolean exists(int slot) {
        return Files.exists(pathFor(slot));
    }

    public static void delete(int slot) throws IOException {
        Files.deleteIfExists(pathFor(slot));
    }

    public void save(int slot) throws IOException {
        Path file = pathFor(slot);
        Files.createDirectories(file.getParent());
        try (ObjectOutputStream out = new ObjectOutputStream(
                new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(file))))) {
            out.writeObject(this);
        }
    }

    public static SaveGame load(int slot) throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(new GZIPInputStream(Files.newInputStream(pathFor(slot)))))) {
            return (SaveGame) in.readObject();
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException("save inválido", e);
        }
    }
}
