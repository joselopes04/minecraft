package jogo.save;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamException;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipException;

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
 *
 * @param seed            seed do gerador de terreno
 * @param columns         blocos das colunas alteradas pelo jogador
 * @param containers      conteúdo dos baús, fornalhas, ...
 * @param hotbar          hotbar do jogador
 * @param inventory       inventário pessoal do jogador
 * @param selectedSlot    slot selecionado na hotbar
 * @param x               posição x do jogador
 * @param y               posição y do jogador
 * @param z               posição z do jogador
 * @param yaw             rotação horizontal da câmara
 * @param pitch           rotação vertical da câmara
 * @param bestZombieKills recorde (usado ao carregar saves anteriores a topKills)
 * @param topKills        fila das melhores pontuações (saves antigos: null)
 * @param health          vida do jogador (saves antigos: 0 = vida cheia)
 * @param day             dia atual do ciclo dia/noite (saves antigos: 0)
 * @param dayTime         hora do dia (saves antigos: 0)
 * @param zombieKills     zombies mortos na ronda atual (saves antigos: 0)
 * @param npcs            NPCs vivos (saves antigos: null)
 * @param drops           itens no chão (saves antigos: null)
 */
public record SaveGame(
        long seed,
        Map<ChunkPos, byte[]> columns,
        Map<BlockPos, Container> containers,
        Container hotbar,
        Container inventory,
        int selectedSlot,
        float x, float y, float z, float yaw, float pitch,
        int bestZombieKills,
        List<Integer> topKills,
        int health,
        int day, float dayTime, int zombieKills,
        List<NpcSave> npcs,
        List<DropSave> drops
) implements Serializable {

    /**
     * O essencial de cada NPC (os objetos do jogo têm Spatials, que não se serializam).
     *
     * @param type   tipo do NPC (nome de uma constante de NpcKind)
     * @param x      posição x
     * @param y      posição y
     * @param z      posição z
     * @param health vida
     * @param tamed  true se é um aliado domesticado
     */
    public record NpcSave(String type, float x, float y, float z, int health, boolean tamed) implements Serializable {}

    /**
     * O essencial de cada item no chão.
     * age: os records leem-se pelo nome dos campos, por isso nos saves antigos (sem age) vem 0.
     *
     * @param item o item (com a quantidade)
     * @param x    posição x
     * @param y    posição y
     * @param z    posição z
     * @param age  segundos desde que foi largado
     */
    public record DropSave(Item item, float x, float y, float z, float age) implements Serializable {}

    // 2: formato por colunas (o 1 era o mundo fixo inteiro num array); saves antigos dão erro em vez de crash
    private static final long serialVersionUID = 2L;

    /**
     * Caminho do ficheiro de um mundo.
     *
     * @param slot número do mundo
     * @return saves/mundoN.dat
     */
    public static Path pathFor(int slot) {
        return Paths.get("saves", "mundo" + slot + ".dat");
    }

    /**
     * Diz se já existe um save para este mundo.
     *
     * @param slot número do mundo
     * @return true se o ficheiro existe
     */
    public static boolean exists(int slot) {
        return Files.exists(pathFor(slot));
    }

    /**
     * Apaga o save de um mundo (sem erro se não existir).
     *
     * @param slot número do mundo
     * @throws IOException se não for possível apagar o ficheiro
     */
    public static void delete(int slot) throws IOException {
        Files.deleteIfExists(pathFor(slot));
    }

    /**
     * Grava o mundo em {@code saves/mundoN.dat}. Escreve primeiro num ficheiro temporário,
     * por isso um fecho a meio da escrita não estraga o save anterior.
     *
     * @param slot número do mundo (1 a 5)
     * @throws SaveException se não for possível escrever o mundo (inclui um campo não serializável num item)
     * @throws IOException   se não for possível criar a pasta ou substituir o ficheiro final
     */
    public void save(int slot) throws IOException {
        save(pathFor(slot), "não foi possível gravar o mundo " + slot);
    }

    /** Grava num ficheiro concreto (usado pelos testes, como {@link #load(Path)}). */
    void save(Path file) throws IOException {
        save(file, "não foi possível gravar " + file);
    }

    private void save(Path file, String errorMessage) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.createDirectories(file.getParent());
        // escreve primeiro num ficheiro temporário: se o jogo fechar a meio, o save antigo fica intacto
        try (ObjectOutputStream out = new ObjectOutputStream(
                new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp))))) {
            out.writeObject(this);
        } catch (IOException e) {
            throw new SaveException(errorMessage, e);
        }
        SaveFiles.replace(tmp, file);
    }

    // Só se aceitam classes do jogo, coleções e tipos básicos: um save alterado à mão não cria outros objetos.
    // Os arrays de primitivos (byte[] das colunas) não são afetados pelo filtro.
    private static final String SAVE_FILTER = "maxdepth=64;jogo.**;java.util.*;java.lang.*;!*";

    /**
     * Lê o save de um mundo.
     *
     * @param slot número do mundo
     * @return o mundo guardado
     * @throws SaveException se o ficheiro foi lido mas não é um save válido (corrompido, alterado, outra versão)
     * @throws IOException   se a leitura do disco falhar (ficheiro em falta, sem permissões, ...)
     */
    public static SaveGame load(int slot) throws IOException {
        return load(pathFor(slot));
    }

    /**
     * Lê um save a partir de um ficheiro, aceitando só classes do jogo, coleções e tipos básicos.
     *
     * @param file ficheiro a ler
     * @return o mundo guardado
     * @throws SaveException se o ficheiro foi lido mas não é um save válido (corrompido, alterado, outra versão)
     * @throws IOException   se a leitura do disco falhar (ficheiro em falta, sem permissões, ...)
     */
    static SaveGame load(Path file) throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file))))) {
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(SAVE_FILTER));
            return (SaveGame) in.readObject();
        } catch (InvalidClassException e) {
            // A mesma exceção serve para o filtro (mensagem com "REJECTED") e para um serialVersionUID diferente
            boolean rejected = e.getMessage() != null && e.getMessage().contains("REJECTED");
            throw new SaveException(rejected
                    ? "save alterado: contém uma classe não permitida"
                    : "save de uma versão incompatível do jogo", e);
        } catch (ObjectStreamException | EOFException | ZipException e) {
            // ficheiro truncado ou com lixo: o disco leu bem, o conteúdo é que está estragado
            throw new SaveException("save corrompido", e);
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new SaveException("save inválido", e);
        }
    }
}
