package jogo.save;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Pontuações do jogo (sem jME, por isso testável): os zombies mortos na ronda atual, as melhores
 * rondas deste mundo e o registo na {@link Leaderboard} comum a todos os mundos.
 *
 * Há duas tabelas porque servem para coisas diferentes: a fila do mundo (até {@link #MAX_WORLD_SCORES})
 * vai no save do mundo e dá o "Recorde" do HUD; a leaderboard (até {@link Leaderboard#MAX_ENTRIES}) junta
 * todos os mundos, e as pontuações de um mundo podem sair dela quando outros mundos a enchem.
 */
public final class ScoreTracker {

    /** Tamanho máximo da fila de pontuações do mundo. */
    public static final int MAX_WORLD_SCORES = 5;

    private final Path leaderboardFile;
    private int currentKills = 0; // zombies mortos desde a última morte do jogador
    private final PriorityQueue<Integer> worldTop = new PriorityQueue<>(); // fila: a pior pontuação fica à cabeça

    /** Cria o contador com a leaderboard do jogo ({@link Leaderboard#DEFAULT_PATH}). */
    public ScoreTracker() {
        this(Leaderboard.DEFAULT_PATH);
    }

    /**
     * Cria o contador com outro ficheiro de leaderboard.
     *
     * @param leaderboardFile ficheiro da leaderboard comum (nos testes, um ficheiro temporário)
     */
    public ScoreTracker(Path leaderboardFile) {
        this.leaderboardFile = leaderboardFile;
    }

    /** Mais um zombie morto na ronda atual. */
    public void addKill() {
        currentKills++;
    }

    /**
     * Fecha a ronda (o jogador morreu): a pontuação entra na fila do mundo e na leaderboard comum,
     * e o contador volta a 0 (o recorde mantém-se).
     *
     * @param day   o dia a que o jogador chegou
     * @param world o número do mundo
     */
    public void endRound(int day, int world) {
        addWorldScore(currentKills);
        recordGlobalScore(currentKills, day, world);
        currentKills = 0;
    }

    /**
     * Junta a pontuação à tabela comum. Só é chamado na morte: ao sair do jogo a ronda continua
     * no save do mundo, e contá-la aí duplicava-a.
     */
    private void recordGlobalScore(int kills, int day, int world) {
        if (kills <= 0) return;
        Leaderboard lb;
        try {
            lb = Leaderboard.load(leaderboardFile);
        } catch (CorruptFileException e) {
            // Ficheiro corrompido: guarda-se à parte (nada se perde) e a tabela recomeça vazia
            try {
                Path bak = Leaderboard.moveAsideCorrupt(leaderboardFile);
                System.err.println("Leaderboard corrompida (" + e.getMessage() + "): guardada em "
                        + bak + "; recomeça vazia");
                lb = new Leaderboard();
            } catch (IOException moveFailed) {
                System.err.println("Leaderboard corrompida e não foi possível guardá-la à parte ("
                        + moveFailed.getMessage() + "): a pontuação não foi registada");
                return;
            }
        } catch (IOException e) {
            // Erro de disco: gravar uma tabela lida só em parte apagava as pontuações que ficaram por ler
            System.err.println("Leaderboard não lida (" + e.getMessage()
                    + "): a pontuação não foi registada para não apagar o ficheiro");
            return;
        }
        lb.add(new ScoreEntry(kills, day, world));
        try {
            lb.save(leaderboardFile);
        } catch (IOException e) {
            System.err.println("Erro ao guardar a leaderboard: " + e.getMessage());
        }
    }

    // Junta uma pontuação à fila do mundo; se passar do máximo, sai a pior (a cabeça)
    private void addWorldScore(int kills) {
        if (kills <= 0) return;
        worldTop.offer(kills);
        if (worldTop.size() > MAX_WORLD_SCORES) worldTop.poll();
    }

    /**
     * Devolve os zombies mortos na ronda atual.
     *
     * @return zombies mortos desde a última morte do jogador
     */
    public int getCurrentKills() {
        return currentKills;
    }

    /**
     * Repõe a contagem da ronda atual (usado ao carregar o save).
     *
     * @param kills zombies mortos (valores negativos ficam 0)
     */
    public void setCurrentKills(int kills) {
        currentKills = Math.max(0, kills);
    }

    /**
     * Calcula o recorde do mundo.
     *
     * @return a melhor pontuação deste mundo, contando com a ronda atual
     */
    public int getBest() {
        return worldTop.isEmpty() ? currentKills : Math.max(currentKills, Collections.max(worldTop));
    }

    /**
     * Melhores pontuações do mundo por ordem decrescente (a ronda atual fica à parte).
     * Percorrer a PriorityQueue não dá ordem, por isso ordena-se uma cópia.
     *
     * @return cópia ordenada da melhor para a pior
     */
    public List<Integer> getWorldTop() {
        List<Integer> list = new ArrayList<>(worldTop);
        list.sort(Collections.reverseOrder());
        return list;
    }

    /**
     * Repõe a fila vinda do save do mundo (null → fila vazia).
     *
     * @param scores pontuações guardadas, ou null
     */
    public void setWorldTop(List<Integer> scores) {
        worldTop.clear();
        if (scores != null) for (Integer k : scores) if (k != null) addWorldScore(k);
    }
}
