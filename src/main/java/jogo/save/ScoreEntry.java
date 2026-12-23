package jogo.save;

/**
 * Uma pontuação da leaderboard: zombies mortos numa ronda, o dia em que acabou e o mundo.
 *
 * @param kills zombies mortos na ronda
 * @param day   dia a que o jogador chegou
 * @param world número do mundo
 */
public record ScoreEntry(int kills, int day, int world) {}
