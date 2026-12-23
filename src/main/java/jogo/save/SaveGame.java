package jogo.save;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import jogo.gameobject.item.Item;
import jogo.interaction.BlockPos;
import jogo.inventory.Container;
import jogo.voxel.ChunkPos;

/**
 * Tudo o que é guardado de um mundo. A Java escreve/lê o objeto inteiro de uma vez
 * (serialização), comprimido com GZIP, em saves/mundoN.dat.
 *
 * O mundo é infinito e gerado a partir da seed, por isso só se guardam as colunas
 * que o jogador alterou; as outras voltam a ser geradas iguais ao carregar.
 */
public record SaveGame(
        long seed,                                  // seed do gerador de terreno
        Map<ChunkPos, byte[]> columns,              // blocos das colunas alteradas pelo jogador
        Map<BlockPos, Container> containers,        // conteúdo dos baús, fornalhas, ...
        Container hotbar,
        Container inventory,
        int selectedSlot,
        float x, float y, float z, float yaw, float pitch, // posição e direção do jogador
        int bestZombieKills,                        // recorde (usado ao carregar saves anteriores a topKills)
        List<Integer> topKills,                     // fila das melhores pontuações (saves antigos: null)
        int health,                                 // vida do jogador (saves antigos: 0 = vida cheia)
        int day, float dayTime, int zombieKills,    // ciclo dia/noite e contagem atual (saves antigos: 0)
        List<NpcSave> npcs,                         // NPCs vivos (saves antigos: null)
        List<DropSave> drops                        // itens no chão (saves antigos: null)
) implements Serializable {

    // O essencial de cada NPC e de cada item no chão (os objetos do jogo têm Spatials, que não se serializam)
    public record NpcSave(String type, float x, float y, float z, int health, boolean tamed) implements Serializable {}
    // age: os records leem-se pelo nome dos campos, por isso nos saves antigos (sem age) vem 0
    public record DropSave(Item item, float x, float y, float z, float age) implements Serializable {}

    // 2: formato por colunas (o 1 era o mundo fixo inteiro num array); saves antigos dão erro em vez de crash
    private static final long serialVersionUID = 2L;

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
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.createDirectories(file.getParent());
        // escreve primeiro num ficheiro temporário: se o jogo fechar a meio, o save antigo fica intacto
        try (ObjectOutputStream out = new ObjectOutputStream(
                new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp))))) {
            out.writeObject(this);
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    // Só se aceitam classes do jogo, coleções e tipos básicos: um save alterado à mão não cria outros objetos.
    // Os arrays de primitivos (byte[] das colunas) não são afetados pelo filtro.
    private static final String SAVE_FILTER = "maxdepth=64;jogo.**;java.util.*;java.lang.*;!*";

    public static SaveGame load(int slot) throws IOException {
        return load(pathFor(slot));
    }

    static SaveGame load(Path file) throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file))))) {
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(SAVE_FILTER));
            return (SaveGame) in.readObject();
        } catch (InvalidClassException e) {
            // A mesma exceção serve para o filtro (mensagem com "REJECTED") e para um serialVersionUID diferente
            boolean rejected = e.getMessage() != null && e.getMessage().contains("REJECTED");
            throw new IOException(rejected
                    ? "save alterado: contém uma classe não permitida"
                    : "save de uma versão incompatível do jogo", e);
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException("save inválido", e);
        }
    }
}
