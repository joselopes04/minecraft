package jogo.gameobject.item;

/**
 * Uma receita de crafting está mal definida (por exemplo, não tem 9 posições).
 * Herda de IllegalArgumentException, por isso os catch existentes continuam a funcionar.
 * Uma grelha que não corresponde a nenhuma receita não é um erro: aí devolve-se null.
 */
public class InvalidRecipeException extends IllegalArgumentException {

    /**
     * Cria a exceção.
     *
     * @param message o que está mal na receita
     */
    public InvalidRecipeException(String message) {
        super(message);
    }
}
