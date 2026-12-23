package jogo.save;

import java.nio.file.Path;

/**
 * Um ficheiro de texto do jogo (a leaderboard) foi lido sem erros de disco, mas tem uma linha inválida.
 * Distingue "ficheiro corrompido" de "não foi possível ler o disco" (que continua a ser uma IOException).
 */
public class CorruptFileException extends SaveException {

    private final transient Path file;

    /**
     * Cria a exceção com uma mensagem que indica o ficheiro, o número da linha e o seu conteúdo.
     *
     * @param file   ficheiro com a linha inválida
     * @param lineNo número da linha (a contar de 1)
     * @param line   conteúdo da linha inválida
     */
    public CorruptFileException(Path file, int lineNo, String line) {
        super(file.getFileName() + ": linha " + lineNo + " inválida: " + line);
        this.file = file;
    }

    /**
     * Devolve o ficheiro com a linha inválida.
     *
     * @return o ficheiro corrompido
     */
    public Path getFile() {
        return file;
    }
}
