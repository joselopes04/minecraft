package jogo.save;

import java.io.IOException;

/**
 * Problema com um ficheiro do jogo (mundo ou leaderboard): o conteúdo não é válido (corrompido, alterado
 * ou de outra versão) ou não foi possível gravá-lo. Um só catch (SaveException e) apanha todos estes casos.
 * Hierarquia: IOException → SaveException → CorruptFileException (linha inválida na leaderboard).
 * Ao ler, um erro de disco (ficheiro em falta, sem permissões) continua a ser uma IOException.
 */
public class SaveException extends IOException {

    private static final long serialVersionUID = 1L;

    /**
     * Cria a exceção só com a mensagem.
     *
     * @param message descrição do problema, mostrada ao jogador
     */
    public SaveException(String message) {
        super(message);
    }

    /**
     * Cria a exceção com a mensagem e a causa original.
     *
     * @param message descrição do problema, mostrada ao jogador
     * @param cause   exceção que originou o problema (ex.: {@code ZipException}, {@code EOFException})
     */
    public SaveException(String message, Throwable cause) {
        super(message, cause);
    }
}
