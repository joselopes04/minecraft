package jogo.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Pontuações fora do NpcAppState (issue #115). */
class ScoreTrackerTest {

    @TempDir
    Path dir;

    private Path file;
    private ScoreTracker scores;

    @BeforeEach
    void setUp() {
        file = dir.resolve("highscores.txt");
        scores = new ScoreTracker(file);
    }

    private void playRound(int kills, int day, int world) {
        for (int i = 0; i < kills; i++) scores.addKill();
        scores.endRound(day, world);
    }

    @Test
    void contaKillsEReiniciaNoFimDaRonda() {
        scores.addKill();
        scores.addKill();
        assertEquals(2, scores.getCurrentKills());

        scores.endRound(1, 1);
        assertEquals(0, scores.getCurrentKills());
        assertEquals(List.of(2), scores.getWorldTop());
    }

    @Test
    void filaDoMundoGuardaSoAsCincoMelhores() {
        for (int k = 1; k <= ScoreTracker.MAX_WORLD_SCORES + 2; k++) playRound(k, 1, 1); // 1..7

        assertEquals(List.of(7, 6, 5, 4, 3), scores.getWorldTop());
    }

    @Test
    void recordeContaComARondaAtual() {
        assertEquals(0, scores.getBest());
        playRound(4, 1, 1);
        assertEquals(4, scores.getBest());
        for (int i = 0; i < 6; i++) scores.addKill();
        assertEquals(6, scores.getBest()); // a ronda atual já passou o recorde
    }

    @Test
    void fimDaRondaGravaNaLeaderboard() throws IOException {
        playRound(3, 5, 2);
        assertEquals(List.of(new ScoreEntry(3, 5, 2)), Leaderboard.load(file).ranking());
    }

    @Test
    void rondaSemKillsNaoGravaNada() {
        scores.endRound(3, 1);
        assertFalse(Files.exists(file));
        assertTrue(scores.getWorldTop().isEmpty());
    }

    // Leaderboard corrompida: vai para highscores.corrupt.txt e a nova tabela fica só com a pontuação nova
    @Test
    void leaderboardCorrompidaEGuardadaAParte() throws IOException {
        String content = "7;3;2\nabc\n";
        Files.writeString(file, content, StandardCharsets.UTF_8);

        playRound(4, 2, 1);

        assertEquals(content, Files.readString(dir.resolve("highscores.corrupt.txt"), StandardCharsets.UTF_8));
        assertEquals(List.of(new ScoreEntry(4, 2, 1)), Leaderboard.load(file).ranking());
    }

    @Test
    void repoeAFilaDoSaveIgnorandoNulosEZeros() {
        scores.setWorldTop(Arrays.asList(3, null, 0, 8));
        assertEquals(List.of(8, 3), scores.getWorldTop());

        scores.setWorldTop(null); // lista em falta
        assertTrue(scores.getWorldTop().isEmpty());
    }

    @Test
    void contagemDoSaveNuncaFicaNegativa() {
        scores.setCurrentKills(-3);
        assertEquals(0, scores.getCurrentKills());
    }
}
