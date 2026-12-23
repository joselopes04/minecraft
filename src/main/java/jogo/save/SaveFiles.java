package jogo.save;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Utilitários comuns à gravação dos ficheiros em saves/. */
final class SaveFiles {

    private SaveFiles() {}

    /**
     * Põe o temporário no lugar do ficheiro final. Com ATOMIC_MOVE quem lê vê o ficheiro antigo ou o
     * novo, nunca um a meio; se o sistema de ficheiros não o suportar, faz uma substituição normal.
     *
     * @param tmp  ficheiro temporário já escrito
     * @param file ficheiro final a substituir
     * @throws IOException se não for possível mover o ficheiro
     */
    static void replace(Path tmp, Path file) throws IOException {
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException | FileAlreadyExistsException e) {
            // Com ATOMIC_MOVE as outras opções são ignoradas e substituir um ficheiro existente
            // depende do sistema: se não der, faz-se a substituição normal
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
