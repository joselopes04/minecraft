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

    // Fila com a pior pontuação à cabeça: é a primeira a sair quando a tabela enche
    private final PriorityQueue<ScoreEntry> queue =
            new PriorityQueue<>(Comparator.comparingInt(ScoreEntry::kills));

    /** Junta uma pontuação; se passar do máximo, sai a pior. Pontuações de 0 são ignoradas. */
    public void add(ScoreEntry e) {
        if (e == null || e.kills() <= 0) return;
        queue.offer(e);
        if (queue.size() > MAX) queue.poll();
    }

    /** @return as pontuações da melhor para a pior (percorrer a fila não dá ordem) */
    public List<ScoreEntry> ranking() {
        List<ScoreEntry> list = new ArrayList<>(queue);
        list.sort(Comparator.comparingInt(ScoreEntry::kills).reversed());
        return list;
    }

    public static Leaderboard load() {
        return load(DEFAULT_PATH);
    }

    /** Lê a tabela; um ficheiro em falta dá uma tabela vazia e as linhas inválidas são ignoradas. */
    public static Leaderboard load(Path file) {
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
                    System.err.println("Linha inválida em " + file.getFileName() + " (linha " + lineNo + "): " + line);
                } else {
                    lb.add(e);
                }
            }
        } catch (IOException e) {
            System.err.println("Erro ao ler " + file + ": " + e.getMessage());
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

    public void save(Path file) throws IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            for (ScoreEntry e : ranking()) out.println(e.kills() + ";" + e.day() + ";" + e.world());
        }
    }
}
