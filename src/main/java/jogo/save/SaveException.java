package jogo.save;

import java.io.IOException;

/**
 * O ficheiro de save foi lido, mas o conteúdo não é um save válido (corrompido, alterado ou de outra versão).
 * Distingue um save estragado de um erro de leitura do disco (que continua a ser uma IOException).
 */
public class SaveException extends IOException {

    public SaveException(String message, Throwable cause) {
        super(message, cause);
    }
}
