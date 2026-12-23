package jogo.save;

import java.io.IOException;

/**
 * Problema com um ficheiro do jogo (mundo ou leaderboard): o conteúdo não é válido (corrompido, alterado
 * ou de outra versão) ou não foi possível gravá-lo. Um só catch (SaveException e) apanha todos estes casos.
 * Hierarquia: IOException → SaveException → CorruptFileException (linha inválida na leaderboard).
 * Ao ler, um erro de disco (ficheiro em falta, sem permissões) continua a ser uma IOException.
 */
public class SaveException extends IOException {

    public SaveException(String message) {
        super(message);
    }

    public SaveException(String message, Throwable cause) {
        super(message, cause);
    }
}
