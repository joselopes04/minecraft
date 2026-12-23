package jogo.save;

/** Uma pontuação da leaderboard: zombies mortos numa ronda, o dia em que acabou e o mundo. */
public record ScoreEntry(int kills, int day, int world) {}
