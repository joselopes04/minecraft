package jogo.save;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Scanner;

/**
 * Tabela de melhores pontuações comum a todos os mundos, guardada em saves/highscores.txt
 * (uma linha por pontuação: kills;dia;mundo).
 */
public final class Leaderboard {

    public static final int MAX = 10;
    public static final Path DEFAULT_PATH = Paths.get("saves", "highscores.txt");

    // Da pior para a melhor: menos kills primeiro; com as mesmas kills, quem chegou a um dia mais baixo
    private static final Comparator<ScoreEntry> WORST_FIRST =
            Comparator.comparingInt(ScoreEntry::kills).thenComparingInt(ScoreEntry::day);

    // Fila com a pior pontuação à cabeça: é a primeira a sair quando a tabela enche
    private final PriorityQueue<ScoreEntry> queue = new PriorityQueue<>(WORST_FIRST);

    /** Junta uma pontuação; se passar do máximo, sai a pior. Pontuações de 0 são ignoradas. */
    public void add(ScoreEntry e) {
        if (e == null || e.kills() <= 0) return;
        queue.offer(e);
        if (queue.size() > MAX) queue.poll();
    }

    /** @return as pontuações da melhor para a pior (percorrer a fila não dá ordem) */
    public List<ScoreEntry> ranking() {
        List<ScoreEntry> list = new ArrayList<>(queue);
        list.sort(WORST_FIRST.reversed());
        return list;
    }

    public static Leaderboard load() throws IOException {
        return load(DEFAULT_PATH);
    }

    /**
     * Lê a tabela; um ficheiro em falta dá uma tabela vazia.
     *
     * @throws IOException se a leitura falhar ou houver uma linha inválida: quem grava a seguir
     *                     não deve escrever por cima, senão perdiam-se as pontuações que não foram lidas
     */
    public static Leaderboard load(Path file) throws IOException {
        Leaderboard lb = new Leaderboard();
        if (!Files.exists(file)) return lb;
        try (Scanner in = new Scanner(file, StandardCharsets.UTF_8)) {
            int lineNo = 0;
            while (in.hasNextLine()) {
                lineNo++;
                String line = in.nextLine().trim();
                if (line.isEmpty()) continue;
                ScoreEntry e = parse(line);
                if (e == null) {
                    throw new IOException(file.getFileName() + ": linha " + lineNo + " inválida: " + line);
                }
                lb.add(e);
            }
            // O Scanner não lança os erros de leitura: para como se o ficheiro tivesse acabado
            if (in.ioException() != null) throw in.ioException();
        }
        return lb;
    }

    // "kills;dia;mundo" -> ScoreEntry, ou null se a linha estiver corrompida
    private static ScoreEntry parse(String line) {
        String[] parts = line.split(";");
        if (parts.length != 3) return null;
        try {
            int kills = Integer.parseInt(parts[0].trim());
            int day = Integer.parseInt(parts[1].trim());
            int world = Integer.parseInt(parts[2].trim());
            return kills > 0 ? new ScoreEntry(kills, day, world) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public void save() throws IOException {
        save(DEFAULT_PATH);
    }

    /** Grava a tabela; escreve primeiro num temporário, para um fecho a meio não cortar o ficheiro. */
    public void save(Path file) throws IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(tmp, StandardCharsets.UTF_8))) {
            for (ScoreEntry e : ranking()) out.println(e.kills() + ";" + e.day() + ";" + e.world());
        }
        SaveFiles.replace(tmp, file);
    }
}
