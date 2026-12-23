package jogo.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Leaderboard comum aos mundos (issue #94). */
class LeaderboardTest {

    @TempDir
    Path dir;

    @Test
    void mantemSoAsMelhoresPorOrdemDecrescente() {
        Leaderboard lb = new Leaderboard();
        for (int k = 1; k <= Leaderboard.MAX + 2; k++) lb.add(new ScoreEntry(k, 1, 1)); // 1..12

        List<ScoreEntry> ranking = lb.ranking();
        assertEquals(Leaderboard.MAX, ranking.size());
        assertEquals(Leaderboard.MAX + 2, ranking.get(0).kills()); // a melhor primeiro
        assertEquals(3, ranking.get(ranking.size() - 1).kills());  // saíram o 1 e o 2
        for (int i = 1; i < ranking.size(); i++) {
            assertTrue(ranking.get(i - 1).kills() >= ranking.get(i).kills());
        }
    }

    @Test
    void ignoraPontuacoesZero() {
        Leaderboard lb = new Leaderboard();
        lb.add(new ScoreEntry(0, 1, 1));
        assertTrue(lb.ranking().isEmpty());
    }

    @Test
    void gravaELeOMesmoRanking() throws IOException {
        Path file = dir.resolve("highscores.txt");
        Leaderboard lb = new Leaderboard();
        lb.add(new ScoreEntry(5, 2, 1));
        lb.add(new ScoreEntry(9, 4, 3));
        lb.save(file);

        assertEquals(lb.ranking(), Leaderboard.load(file).ranking());
        assertFalse(Files.exists(dir.resolve("highscores.txt.tmp"))); // o temporário é movido para o ficheiro final
    }

    // Empate nas kills: fica à frente quem chegou a um dia mais alto, e é o outro que sai quando a tabela enche
    @Test
    void desempataPeloDia() {
        Leaderboard lb = new Leaderboard();
        for (int i = 0; i < Leaderboard.MAX - 1; i++) lb.add(new ScoreEntry(10, 5, 1));
        lb.add(new ScoreEntry(3, 2, 1));
        lb.add(new ScoreEntry(3, 7, 2)); // a tabela passa de 10: sai o 3 do dia 2

        List<ScoreEntry> ranking = lb.ranking();
        assertEquals(Leaderboard.MAX, ranking.size());
        assertEquals(new ScoreEntry(3, 7, 2), ranking.get(ranking.size() - 1));
    }

    @Test
    void ficheiroEmFaltaDaTabelaVazia() {
        assertTrue(Leaderboard.load(dir.resolve("nao-existe.txt")).ranking().isEmpty());
    }

    @Test
    void ignoraLinhasCorrompidas() throws IOException {
        Path file = dir.resolve("highscores.txt");
        Files.writeString(file, "7;3;2\nabc\n1;2\n-3;1;1\n4;1;5\n", StandardCharsets.UTF_8);

        List<ScoreEntry> ranking = Leaderboard.load(file).ranking();
        assertEquals(List.of(new ScoreEntry(7, 3, 2), new ScoreEntry(4, 1, 5)), ranking);
    }
}
