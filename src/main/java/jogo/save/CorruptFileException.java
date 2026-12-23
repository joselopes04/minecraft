package jogo.save;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Um ficheiro de save foi lido sem erros de disco, mas o conteúdo não é válido.
 * Distingue "ficheiro corrompido" de "não foi possível ler o disco" (que continua a ser uma IOException).
 */
public class CorruptFileException extends IOException {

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
