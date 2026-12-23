package jogo.save;

import java.nio.file.Path;

/**
 * Um ficheiro de texto do jogo (a leaderboard) foi lido sem erros de disco, mas tem uma linha inválida.
 * Distingue "ficheiro corrompido" de "não foi possível ler o disco" (que continua a ser uma IOException).
 */
public class CorruptFileException extends SaveException {

    private final transient Path file;

    public CorruptFileException(Path file, int lineNo, String line) {
        super(file.getFileName() + ": linha " + lineNo + " inválida: " + line);
        this.file = file;
    }

    /** @return o ficheiro corrompido */
    public Path getFile() {
        return file;
    }
}
