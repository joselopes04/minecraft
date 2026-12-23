package jogo.save;

import java.nio.file.Path;

/**
 * Um ficheiro de texto do jogo (a leaderboard) foi lido sem erros de disco, mas tem uma linha inválida.
 * Distingue "ficheiro corrompido" de "não foi possível ler o disco" (que continua a ser uma IOException).
 */
public class CorruptFileException extends SaveException {

    private static final long serialVersionUID = 1L;

    private final transient Path file;

    /**
     * Cria a exceção para uma linha inválida.
     *
     * @param file   ficheiro que estava a ser lido
     * @param lineNo número da linha inválida (a contar de 1)
     * @param line   conteúdo da linha inválida
     */
    public CorruptFileException(Path file, int lineNo, String line) {
        super(file.getFileName() + ": linha " + lineNo + " inválida: " + line);
        this.file = file;
    }

    /**
     * Devolve o ficheiro onde foi encontrada a linha inválida.
     *
     * @return o ficheiro corrompido
     */
    public Path getFile() {
        return file;
    }
}
